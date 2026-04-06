# Booking Service

## Tổng quan
- Quản lý booking: tạo, sửa, huỷ và tra cứu booking của user, đồng thời phối hợp với Room Service và Payment Service để đảm bảo trạng thái đồng nhất trên cả hệ thống.
- Ghi lại `SagaStatus` trong bảng `bookings`, lưu event ra `outbox_events` và dùng `OutboxRelay` để push các sự kiện Kafka như `booking.created`, `booking.cancelled`.
- Đăng ký với Eureka (`server.port=8003`) và dùng Spring Security + filter JWT (đọc header `X-Auth-User-Id`, `X-Auth-Roles`, `X-Auth-Scopes`) để xác thực mọi request trước khi vào controller.

## Kiến trúc & luồng chính
- `BookingController` mở các endpoint `/bookings` với ràng buộc `@PreAuthorize`: chỉ user có `ROLE_USER` hoặc scope `booking.read` được phép xem hoặc thao tác booking của chính mình.
- `BookingServiceImpl` tính giá dựa vào `RoomResponse` từ Room Service (gọi qua `RestTemplate` đến `roomservice.url`), lưu booking mới với `status=PENDING`, `sagaStatus=STARTED`, và tạo `CreateBookingEvent` để ghi vào `outbox_events`.
- Hai annotation Resilience4j (`@CircuitBreaker`, `@Retry`) bảo vệ việc gọi Room Service; cấu hình sliding window 10, 50% failure, retry 3 lần, fallback ném `GlobalException`.
- Sau khi event được đưa vào outbox, `OutboxRelay` (đánh dấu bằng `@Scheduled`) sẽ gửi payload JSON lên Kafka (đổi tên `BOOKING_CREATED` → topic `booking.created`). Nếu gửi thất bại, tăng `retryCount` và chuyển trạng thái là `FAILED` sau số lần cho phép.
- `BookingSagaEventConsumer` nghe các topic của Room/Payment rồi mời `SagaOrchestrator` cập nhật trạng thái `SagaStatus`: từ `BOOKING_CREATED` → `ROOM_RESERVED` → `PAYMENT_DONE` → `COMPLETED`, qua các lần modify/cancel đều thay đổi state và có thể xủ lý compensaion.
- Nếu có lỗi, `ExceptionHandlers` trả về `ErrorMessage` kiểu `{message, reason, code}` để frontend xử lý.

## Công nghệ chính

| Thành phần    | Giá trị |
|--------------|---------|
| Ngôn ngữ      | Java 21 |
| Framework    | Spring Boot 3.2.5, Spring Cloud 2023.0.1 |
| Database     | MySQL, Spring Data JPA (`booking_service` schema) |
| Kafka        | Spring Kafka (manual ack listener, idempotent producer) |
| Resilience   | Resilience4j Circuit Breaker + Retry |
| Discovery    | Netflix Eureka client |
| Security     | Spring Security với filter đọc header `X-Auth-*` |

## API chính

| Method | Endpoint | Mô tả | Yêu cầu quyền |
|--------|----------|-------|---------------|
| `GET` | `/bookings/{id}` | Lấy booking theo ID, chỉ được truy cập nếu là owner hoặc token có `SCOPE_booking.read`. | `ROLE_USER` hoặc `SCOPE_booking.read` |
| `GET` | `/bookings/my?page={page}&size={size}` | Trang danh sách booking của user hiện tại (pagination). | `ROLE_USER` |
| `POST` | `/bookings` | Tạo booking mới, lưu saga status `STARTED`, ghi event `BOOKING_CREATED`. | `ROLE_USER` |
| `POST` | `/bookings/{id}/modify` | Tạo trạng thái pending, push `BOOKING_MODIFY_STARTED` và chờ room mới. | `ROLE_USER` |
| `POST` | `/bookings/{id}/cancel` | Khởi cancel (chỉ khi còn `PENDING`), push `BOOKING_CANCELLED`. | `ROLE_USER` |

### Payload mẫu

```json
{
  "roomId": 12,
  "checkInDate": "2026-05-15",
  "checkOutDate": "2026-05-17",
  "paymentMethod": "VNPAY"
}
```

- `checkInDate`/`checkOutDate` phải lớn hơn ngày hiện tại và `checkOutDate` lớn hơn `checkInDate` (được enforce bằng `@Future` và `@AssertTrue`).
- `ModifyBookingRequest` có cùng các trường ngoại trừ `paymentMethod`, dùng để đặt giá trị `pending*`.
- `BookingResponse` trả về `roomResponse`, `totalPrice`, `status`, `sagaStatus`, `failureReason`, `createdAt`, `updatedAt`.

## Saga & event Kafka

- Booking tạo `CreateBookingEvent`/`ModifyBookingEvent`/`CancelBookingEvent` rồi lưu vào `outbox_events`. `OutboxRelay` chuyển event ra Kafka (cái tên event được chuyển sang dạng `booking.created`, `booking.modify.started`, `booking.cancelled`).
- `BookingSagaEventConsumer` lắng nghe topic room/payment để gọi `SagaOrchestrator` cập nhật `SagaStatus`.
  - `room.reserved` → `SagaStatus.ROOM_RESERVED` hoặc trạng thái modify (NEW_ROOM_RESERVED → RELEASE/COMPENSATE).
  - `room.reserve.failed`/`room.release.failed` → ghi lỗi (`failureReason`) và có thể emit event cancel hoặc retry.
  - `payment.success` → gọi `ConfirmBookingEvent` (topic `booking.confirmed`), cập nhật `status=CONFIRMED`.
  - `payment.failed` → đặt `sagaStatus=COMPENSATING`, phát `booking.cancelled` và chuyển `status=CANCELLED`.

## Tổng quan topic

| Topic | Tác giả | Ý nghĩa |
|-------|---------|---------|
| `booking.created` | Booking/OutboxRelay | Room service reserve phòng ban đầu |
| `booking.modify.started` | Booking | Room service reserve phòng mới khi sửa |
| `booking.cancelled` | Booking/Saga | Room service release phòng trong cancel/compensation |
| `booking.confirmed` | Saga | Payment service cập nhật payment status thành SUCCESS |
| `room.reserved` | Room service | Booking service tiếp tục xử lý khi phòng đã được giữ |
| `room.reserve.failed` | Room service | Room busy, Booking chuyển trạng thái error |
| `room.released` | Room service | Booking service hoàn tất huỷ hoặc modify |
| `room.release.failed` | Room service | Force rollback hoặc báo lỗi |
| `payment.success` | Payment service | Saga xác nhận booking thành công |
| `payment.failed` | Payment service | Saga khởi compensation, release room |

## Cấu trúc dữ liệu chính

- `bookings` (entity `Booking`)
  - Các cột quan trọng: `user_id`, `room_id`, `check_in_date`, `check_out_date`, `total_price`.
  - `status`: `PENDING`, `CONFIRMED`, `CANCELLED`, `FAILED`.
  - `saga_status`: xem enum `SagaStatus` (STARTED, ROOM_RESERVED, NEW_ROOM_RESERVED, MODIFY_STARTED, MODIFY_COMPLETED, PAYMENT_DONE, CANCEL_STARTED, CANCEL_COMPLETED, COMPENSATING, ...).
  - `pending_room_id`, `pending_check_in_date`, `pending_total_price` để lưu trạng thái sửa.
  - `failure_reason`: lý do sai để phản hồi.
  - `created_at`, `updated_at` được tự động cập nhật.

- `outbox_events` (entity `OutboxEvent`)
  - `booking_id`, `event_type`, `payload` (JSON), `status` (`PENDING`, `SENT`, `FAILED`), `retry_count`, `created_at`, `sent_at`.
  - `OutboxRelay` đọc bản ghi `PENDING`, gửi Kafka qua `KafkaTemplate` và mark `SENT`.

## Cấu hình môi trường chính

| Biến | Mô tả | Giá trị mặc định |
|------|-------|------------------|
| `SPRING_DATASOURCE_URL` | DSN MySQL | `jdbc:mysql://localhost:3306/booking_service` |
| `SPRING_DATASOURCE_USERNAME` | MySQL user | `root` |
| `SPRING_DATASOURCE_PASSWORD` | MySQL pass | `Manh2004` |
| `KAFKA_SERVERS` | Kafka bootstrap | `localhost:9092` |
| `ROOMSERVICE_URL` | Gọi Room Service qua RestTemplate | `http://localhost:8002` |
| `EUREKA_CLIENT_SERVICE_DEFAULT_ZONE` | Eureka server | `http://localhost:8761/eureka` |
| `server.port` | HTTP port | `8003` |
| `outbox.relay.fixed-delay-ms` | Delay cho job relay | `1000` |
| `outbox.relay.batch-size` | Số bản ghi gửi một lần | `20` |
| `outbox.relay.max-retry` | Retry tối đa nếu gửi Kafka fail | `5` |
| `resilience4j.circuitbreaker.instances.roomservice.sliding-window-size` | Kích thước window | `10` |
| `resilience4j.circuitbreaker.instances.roomservice.minimum-number-of-calls` | Số call tối thiểu | `5` |
| `resilience4j.circuitbreaker.instances.roomservice.failure-rate-threshold` | Ngưỡng lỗi (%) | `50` |
| `resilience4j.retry.instances.roomservice.max-attempts` | Số lần thử lại | `3` |
| `resilience4j.retry.instances.roomservice.wait-duration` | Khoảng chờ | `500ms` |

## Chạy & kiểm thử

- Dùng Maven wrapper:
  - Build: `./mvnw clean package`
  - Chạy: `./mvnw spring-boot:run`
- Trong Docker Compose: `docker compose up bookingservice --build`
- Kiểm thử: `./mvnw test`

## Ghi chú vận hành

- Luôn truyền `X-Auth-User-Id`, `X-Auth-Roles` và `X-Auth-Scopes` (gateway hoặc Auth Service cấp) để `JwtTokenFilter` đặt `Authentication`.
- `GET /bookings/{id}` chấp nhận token có scope `booking.read` ngoài `ROLE_USER`.
- `POST /bookings`, `/bookings/{id}/modify`, `/bookings/{id}/cancel` chỉ dành cho user có `ROLE_USER`.
- Actuator mở các endpoint: `health`, `info`, `metrics`, `circuitbreakers`, `circuitbreakerevents`, `retries`, `retryevents`.
- `SagaStatus` giúp theo dõi: `STARTED`, `ROOM_RESERVED`, `PAYMENT_DONE`, `MODIFY_STARTED`, `MODIFY_COMPLETED`, `CANCEL_STARTED`, `CANCEL_COMPLETED`, `COMPENSATING`, `MODIFY_FAILED`, `CANCEL_FAILED`.
