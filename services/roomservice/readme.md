# Room Service

## Tổng quan
- Quản lý danh mục phòng: tạo, cập nhật, xoá, tìm kiếm và trả về thông tin chi tiết gồm ảnh.
- Đảm bảo trạng thái phòng thông qua Kafka Saga: khi Booking Service phát `booking.created`, `booking.modify.started`, `booking.cancelled`, Room Service sẽ reserve/release và phản hồi lại bằng các event `room.reserved`, `room.released`, ... để Saga có thể tiếp tục.
- Kết nối với Eureka (`server.port=8002`), dùng Spring Security với `JwtTokenFilter` để phân quyền các endpoint không phải GET/search.

## Kiến trúc & luồng chính
- `RoomController` cung cấp:
  - GET `/rooms` và `/rooms/{id}` mở (không cần auth) để khách xem thông tin.
  - POST `/rooms/search` để lọc theo tên, giá, tầng, loại.
  - POST `/rooms` & `/rooms/{id}` chỉ cho `ROLE_ADMIN`.
  - DELETE `/rooms/{id}` yêu cầu `ROLE_USER` và chỉ cho phép khi `roomStatus=RESERVED`.
- `RoomServiceImpl`:
  - Tạo phòng (`CreateRoomRequest`) lưu `Room` và `Image`, mặc định `roomStatus=AVAILABLE`.
  - Cập nhật từng trường nếu khác null.
  - Tìm kiếm dùng repository query tùy chọn (roomNumber LIKE, price <=, floor =, roomType =, status = AVAILABLE).
  - Xoá chỉ khi `roomStatus=RESERVED` (logic hiện tại) và ném `GlobalException` nếu lỗi.
- Khi nhận Kafka event:
  - `booking.created`: `reserveRoom` dùng `findByIdForUpdate` (pessimistic lock). Nếu phòng đang AVAILABLE, chuyển sang `RESERVED`, tạo `RoomReservation(status=ACTIVE)` và `ProcessedEvent` để tránh xử lý lại. Sau đó publish `RoomReservedEvent`. Nếu phòng không đủ (không available hoặc lỗi), publish `RoomReserveFailedEvent`.
  - `booking.modify.started`: `reserveRoomForModify` kiểm tra phòng mới đã có reservation chưa, nếu chưa tạo reservation tương tự và publish `RoomReservedEvent`.
  - `booking.cancelled`: `releaseRoom` tìm `RoomReservation.ACTIVE`, chuyển status RELEASED, release `Room`, publish `RoomReleasedEvent`. Nếu có lỗi (ví dụ lưu reservation thất bại), publish `RoomReleaseFailedEvent`.
  - `ProcessedEvent` giúp idempotency theo `eventId` (được Booking service tạo).
- `RoomEventProducer` dùng `KafkaTemplate` + `ObjectMapper` để gửi event JSON, `RoomEventConsumer` đọc topic bằng manual ack, ack sau khi xử lý thành công, catch `AlreadyReservedException` để log và ack tránh reprocess.

## Công nghệ chính

| Thành phần | Giá trị |
|------------|---------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.2.5, Spring Cloud 2023.0.1 |
| Database | MySQL, Spring Data JPA (`rooms`, `room_reservation`, `processed_event`, `image`) |
| Messaging | Spring Kafka (manual ack consumer, idempotent producer) |
| Security | Spring Security + JwtTokenFilter, phân quyền theo role |
| Discovery | Netflix Eureka client |

## API

| Method | Endpoint | Mô tả | Auth |
|--------|----------|-------|------|
| `GET` | `/rooms` | Lấy page phòng (mở cho tất cả). | none |
| `GET` | `/rooms/{id}` | Thông tin chi tiết phòng (bao gồm danh sách URL ảnh). | none |
| `POST` | `/rooms/search` | Tìm theo `roomNumber`, `pricePerNight`, `floor`, `roomType` (filter nullable). | none |
| `POST` | `/rooms` | Tạo phòng mới với danh sách ảnh. | `ROLE_ADMIN` |
| `POST` | `/rooms/{id}` | Cập nhật từng trường, không ảnh. | `ROLE_ADMIN` |
| `DELETE` | `/rooms/{id}` | Chỉ được xóa khi đang `RoomStatus.RESERVED`. | `ROLE_USER` |

### Request object

- `CreateRoomRequest`: `roomNumber`, `pricePerNight`, `floor`, `description`, `roomType`, `List<String> url`.
- `UpdateRoomRequest`: các trường giống create nhưng không có `url`.
- `SearchQuery`: optional `roomNumber`, `pricePerNight`, `floor`, `roomType`.

`RoomResponse` trả về: `roomNumber`, `pricePerNight`, `floor`, `description`, `roomType`, `roomStatus`, `createdAt`, `updateAt`, `url` (list).

## Luồng dữ liệu & saga

1. Booking service ghi `CreateBookingEvent`/`ModifyBookingEvent`/`CancelBookingEvent` có `eventId` uuid.
2. `RoomEventConsumer` (group `room-service-group`) nhận event:
   - Nếu event đã xử lý (`ProcessedEvent.eventId` tồn tại) thì ack ngay và log.
   - Nếu chưa, dùng `RoomRepository.findByIdForUpdate` để lock record, thay đổi trạng thái (reserve/release), lưu `RoomReservation` và `ProcessedEvent`.
3. `RoomEventProducer` gửi `RoomReservedEvent`, `RoomReleasedEvent`, `RoomReserveFailedEvent`, `RoomReleaseFailedEvent` với key = `bookingId`.
4. Saga booking tiếp tục với room events để hoàn tất modify/cancel/confirm.

## Kafka topics

| Topic | Vai trò | Mô tả |
|-------|---------|-------|
| `booking.created` | Consumer | Nhận event tạo booking để reserve phòng. |
| `booking.modify.started` | Consumer | Reserve phòng mới khi sửa booking. |
| `booking.cancelled` | Consumer | Release phòng khi huỷ hoặc compensation. |
| `room.reserved` | Producer | Báo booking đã giữ được phòng. |
| `room.reserve.failed` | Producer | Báo thất bại do phòng đã bị giữ hoặc lỗi. |
| `room.released` | Producer | Báo phòng đã release xong. |
| `room.release.failed` | Producer | Báo không release được phòng. |

## Dữ liệu chính

- `rooms` (`Room` entity) có: `id`, `room_number`, `price_per_night`, `floor`, `description`, `room_type` (`SINGLE`, `DOUBLE`), `room_status` (`AVAILABLE`, `RESERVED`, `OCCUPIED`), timestamps, list `Image`.
- `image`: `id`, `url`, foreign key `room_id`.
- `room_reservation`: `booking_id`, `room_id`, `created_at`, `status` (`ACTIVE`, `RELEASED`). Theo dõi các reservation đang giữ để release đúng.
- `processed_event`: `event_id` (UUID), `event_type`, `created_at`. Dùng để đảm bảo idempotency cho từng event (`ProcessedEventRepository.existsByEventId`).

## Cấu hình môi trường

| Biến | Mô tả | Giá trị mặc định |
|------|-------|------------------|
| `SPRING_DATASOURCE_URL` | JDBC MySQL | `jdbc:mysql://localhost:3306/room_service` |
| `SPRING_DATASOURCE_USERNAME` | MySQL user | `root` |
| `SPRING_DATASOURCE_PASSWORD` | MySQL pass | `Manh2004` |
| `KAFKA_SERVERS` | Kafka bootstrap | `localhost:9092` |
| `server.port` | HTTP port | `8002` |
| `EUREKA_CLIENT_SERVICE_DEFAULT_ZONE` | Eureka | `http://localhost:8761/eureka` |
| `management.endpoints.web.exposure.include` | Actuator | `health,info,metrics,circuitbreakers,circuitbreakerevents,retries,retryevents` |

## Chạy & kiểm thử

- Build & run: `./mvnw clean package` → `./mvnw spring-boot:run`.
- Docker Compose: `docker compose up roomservice --build`.
- Test: `./mvnw test`.

## Ghi chú vận hành

- `JwtTokenFilter` đọc `X-Auth-User-Id`, `X-Auth-Roles`, `X-Auth-Scopes` để tạo `Authentication`.
- `POST /rooms` và `/rooms/{id}` đều cần quyền `ROLE_ADMIN`.
- `DELETE /rooms/{id}` chỉ chạy khi `RoomStatus.RESERVED` (logic hiện tại), còn `RoomRepository` không xoá phòng đang `AVAILABLE`.
- `RoomEventConsumer` dùng manual ack; ack sau khi xử lý thành công, nếu gặp `AlreadyReservedException` sẽ ack để tránh reconsume.
- `RoomReservation` (+ `ProcessedEvent`) giữ track để release đúng room cho booking đó.
