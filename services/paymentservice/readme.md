# Payment Service

## Tổng quan
- Thanh toán cho booking đã được room service giữ, tích hợp với gateway VNPay và Auth service.
- Service fetch booking thông qua access token của dịch vụ (`service-token`) và kiểm tra user/saga status trước khi gọi VNPay.
- Sau khi callback từ VNPay về, cập nhật trạng thái trong bảng `payment` rồi phát Kafka events `payment.success` hoặc `payment.failed`. Bên cạnh đó, service lắng nghe `booking.confirmed` để đóng payment.

## Kiến trúc & luồng chính
- Khi user gọi `POST /payment/checkout`, `PaymentServiceImpl`:
  - Lấy service access token từ Auth Service (`/auth/service-token`) dùng client id/secret/scope được cấu hình.
  - Gọi Booking Service (`/bookings/{bookingId}`) qua RestTemplate, kiểm tra booking thuộc user hiện tại và đang ở trạng thái `ROOM_RESERVED`.
  - Tạo bản ghi `Payment` với `status=PENDING`, `txnRef=bookingId + timestamp`, sau đó gọi `VnPayService.createPaymentUrl` để nhận URL redirect.
- Callback VNPay (`GET /payment/callback`) không yêu cầu auth, dùng `VnPayService.verifySignature` để đảm bảo tính toàn vẹn. Dựa vào `vnp_ResponseCode`, cập nhật payment thành `SUCCESS` hoặc `FAILED` và phát Kafka event tương ứng.
- `PaymentProducerEvent` gửi `PaymentSuccessEvent` / `PaymentFailedEvent` lên topic `payment.success` / `payment.failed`.
- `PaymentConsumerEvent` lắng nghe topic `booking.confirmed` (Kafka group `booking-saga-group`, manual ack) để đánh dấu payment đã được confirm bởi saga.
- Security: `JwtTokenFilter` đọc header `X-Auth-*`; `POST /payment/checkout` yêu cầu `ROLE_USER`, `GET /payment/callback` luôn cho phép.

## Công nghệ chính

| Thành phần | Giá trị |
|------------|---------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.2.5, Spring Cloud 2023.0.1 |
| Database | MySQL (`payment_service`), Spring Data JPA |
| Messaging | Spring Kafka (KafkaTemplate producer + manual ack consumer) |
| Security | Spring Security + custom JwtTokenFilter |
| External | VNPay sandbox + Auth service |

## API

| Method | Endpoint | Mô tả | Auth |
|--------|----------|-------|------|
| `POST` | `/payment/checkout` | Tạo payment VNPay cho booking (only `ROLE_USER`). | `ROLE_USER` |
| `GET` | `/payment/callback` | VNPay gọi lại để thông báo kết quả. | Public |

### Payload

```json
{
  "bookingId": 15
}
```

- Gọi `checkout` sẽ gọi Booking Service để đảm bảo booking hiện tại thuộc user và `sagaStatus` đã là `ROOM_RESERVED`.
- `callback` nhận map `params` từ VNPay và trả về chuỗi `redirect:/payment-result` (có thể đẩy về frontend).

## Luồng thanh toán
1. `PaymentService.checkout`: gọi Auth Service lấy `accessToken`, xác thực booking, tạo `Payment` (status PENDING) và trả URL VNPay.
2. VNPay chuyển user tới gateway; khi thanh toán xong, VNPay redirect về `/payment/callback` kèm `vnp_ResponseCode`, `vnp_SecureHash`.
3. `VnPayService.verifySignature` so sánh `vnp_SecureHash` (HmacSHA512). Nếu hợp lệ:
   - `responseCode == "00"`: status `SUCCESS`, set `paidAt`, publish `payment.success`.
   - Ngược lại: status `FAILED`, publish `payment.failed`.
4. Saga sẽ nhận event, nếu booking confirm thì `PaymentConsumerEvent` cập nhật `Payment.status = SUCCESS`.

## Sự kiện Kafka

| Topic | Vai trò | Ý nghĩa |
|-------|---------|---------|
| `payment.success` | Produced | Booking service nhận được event để confirm booking. |
| `payment.failed` | Produced | Booking service khởi compensation rồi huỷ booking. |
| `booking.confirmed` | Consumed | Khi booking confirm, Payment đánh dấu `status=SUCCESS`. |

## Dữ liệu chính

- `payment` (entity `Payment`)
  - `id`, `booking_id`, `user_id`, `amount`, `txn_ref`, `transaction_id`, `payment_url`.
  - `status`: `PaymentStatus` enum (`PENDING`, `SUCCESS`, `FAILED`, `CANCELLED`, `REFUNDED`).
  - `provider`: tên cổng (mặc định `VNPAY`), `created_at`, `paid_at`.
  - `confirmPayment()` được gọi khi consumer đọc `booking-confirmed`.
  - `PaymentRepository` hỗ trợ `existsByBookingIdAndStatusIn(...)` để tránh duplicate payment và `findByTxnRef`.

## Cấu hình môi trường

| Biến | Mô tả | Mặc định |
|------|-------|----------|
| `SPRING_DATASOURCE_URL` | JDBC MySQL | `jdbc:mysql://localhost:3306/payment_service` |
| `SPRING_DATASOURCE_USERNAME` | MySQL user | `root` |
| `SPRING_DATASOURCE_PASSWORD` | MySQL pass | `Manh2004` |
| `KAFKA_SERVERS` | Kafka bootstrap | `localhost:9092` |
| `bookingservice.url` | Gọi Booking Service | `http://localhost:8080` |
| `authservice.url` | Gọi Auth Service | `http://localhost:8000` |
| `payment.service-auth.client-id` | Client ID lấy service token | `payment-service` |
| `payment.service-auth.client-secret` | Client secret | `payment-service-secret` |
| `payment.service-auth.scope` | Scope | `booking.read` |
| `vnpay.tmnCode` | VNPay TmnCode | `default` |
| `vnpay.hashSecret` | VNPay secret | `default` |
| `vnpay.paymentUrl` | VNPay payment URL | `https://sandbox.vnpayment.vn/paymentv2/vpcpay.html` |
| `vnpay.returnUrl` | VNPay return | `http://localhost:3000/payment/result` |
| `vnpay.expireMinutes` | Thời hạn đơn (phút) | `15` |
| `server.port` | HTTP port | `8004` |
| `EUREKA_CLIENT_SERVICE_DEFAULT_ZONE` | Eureka | `http://localhost:8761/eureka` |

## Chạy & kiểm thử

- Build & chạy: `./mvnw clean package` → `./mvnw spring-boot:run`.
- Trong Compose: `docker compose up paymentservice --build`.
- Kiểm thử: `./mvnw test`.

## Ghi chú vận hành

- Tiêu đề `X-Auth-User-Id`, `X-Auth-Roles`, `X-Auth-Scopes` (gateway/Auth Service cấp) bắt buộc cho `checkout`.
- `callback` do VNPay gọi nên không cần auth và luôn trả về `ResponseEntity.ok`.
- `VnPayService` dùng MD5/HmacSHA512 để tạo `vnp_SecureHash` và xác thực callback.
- Sau khi callback thành công, Kafka `payment.success` được phát để Booking Service tiếp tục confirm.
- Nếu cần loại bỏ duplicate checkout, `existsByBookingIdAndStatusIn` bảo vệ các `PENDING`/`SUCCESS` đang hoạt động.
