# 📊 Microservices System — Analysis and Design

## Hotel Booking System

This document outlines the business logic analysis and service-oriented design for the **Hotel Room Booking** use case in the microservices-based system.

**References:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung DN (2024)

---

## 1. 🎯 Problem Statement

- **Domain**: Hospitality / Hotel Management
- **Problem**: Quản lý quy trình đặt phòng khách sạn theo cách thủ công gây ra nhiều vấn đề: đặt phòng trùng lịch, thiếu khả năng thanh toán trực tuyến, khó theo dõi trạng thái booking và không thể mở rộng khi lượng khách hàng tăng cao. Hệ thống cần đảm bảo tính nhất quán dữ liệu ngay cả khi xảy ra lỗi ở bất kỳ bước nào trong quy trình.
- **Users/Actors**:
  - **Guest (ROLE_USER)**: Khách hàng đặt phòng, xem danh sách phòng, thanh toán, hủy/sửa đặt phòng.
  - **Admin (ROLE_ADMIN)**: Quản trị viên tạo/cập nhật/xóa thông tin phòng.
  - **Payment Provider (VNPay)**: Hệ thống bên ngoài xử lý giao dịch thanh toán trực tuyến.
  - **Payment Service (Service Actor)**: Dịch vụ nội bộ gọi Booking Service bằng service token để cập nhật trạng thái.
- **Scope**:
  - **In scope**: Đăng ký/đăng nhập, tìm kiếm phòng, đặt phòng, thanh toán VNPay, hủy/sửa đặt phòng, xác thực JWT, quản lý phòng (admin).
  - **Out of scope**: Quản lý nhân viên, phân hệ kế toán, quản lý dịch vụ khách sạn (spa, restaurant), multi-hotel support.

---

## 2. 🧩 Service-Oriented Analysis

### 2.1 Business Process Decomposition

#### Use Case: Đặt phòng và thanh toán

| Bước | Hoạt động                          | Actor               | Mô tả                                                                                      |
|------|------------------------------------|---------------------|--------------------------------------------------------------------------------------------|
| 1    | Tìm kiếm phòng                     | Guest               | Khách hàng tìm kiếm phòng theo loại phòng, giá, tầng; xem danh sách phòng khả dụng         |
| 2    | Xem chi tiết phòng                 | Guest               | Xem thông tin đầy đủ: hình ảnh, mô tả, giá/đêm, loại phòng                                 |
| 3    | Đăng nhập / Đăng ký                | Guest               | Xác thực danh tính trước khi đặt phòng                                                      |
| 4    | Tạo đặt phòng                      | Guest               | Chọn phòng, ngày check-in/check-out, phương thức thanh toán → Tạo booking                   |
| 5    | Đặt trước phòng                    | Room Service        | Hệ thống tự động đặt trước phòng sau khi tạo booking (Saga: ROOM_RESERVED)                  |
| 6    | Khởi tạo thanh toán                | Guest               | Khách hàng nhấn "Thanh toán" → Nhận URL thanh toán VNPay                                   |
| 7    | Thanh toán                         | Guest + VNPay       | Khách hàng hoàn tất thanh toán trên cổng VNPay                                              |
| 8    | Xác nhận thanh toán                | Payment Service     | VNPay callback → Payment Service xác nhận giao dịch, cập nhật trạng thái booking            |
| 9    | Xác nhận đặt phòng                 | Booking Service     | Nhận sự kiện payment success → Chuyển booking sang CONFIRMED                               |
| 10   | Xem lịch sử đặt phòng             | Guest               | Khách hàng xem danh sách các booking của mình                                               |

#### Use Case: Hủy / Sửa đặt phòng

| Bước | Hoạt động                          | Actor               | Mô tả                                                                                      |
|------|------------------------------------|---------------------|--------------------------------------------------------------------------------------------|
| 1    | Yêu cầu hủy/sửa               | Guest               | Khách hàng gửi yêu cầu hủy hoặc sửa đổi booking (ngày, phòng mới)                         |
| 2    | Đặt phòng mới (khi sửa)           | Room Service        | Đặt trước phòng mới (Saga: NEW_ROOM_RESERVED)                                              |
| 3    | Giải phóng phòng cũ                | Room Service        | Giải phóng phòng hiện tại (Saga: OLD_ROOM_RELEASED / ROOM_RELEASED)                        |
| 4    | Cập nhật booking                   | Booking Service     | Cập nhật dữ liệu booking, chuyển trạng thái MODIFY_COMPLETED / CANCEL_COMPLETED            |
| 5    | Xử lý bù trừ (khi thất bại)       | Booking + Room      | Nếu bất kỳ bước nào thất bại, Saga tự động rollback về trạng thái ban đầu                  |

#### Use Case: Quản lý phòng (Admin)

| Bước | Hoạt động                          | Actor               | Mô tả                                                                                      |
|------|------------------------------------|---------------------|--------------------------------------------------------------------------------------------|
| 1    | Tạo phòng mới                      | Admin               | Nhập thông tin phòng: số phòng, giá, tầng, loại phòng, hình ảnh                            |
| 2    | Cập nhật phòng                     | Admin               | Sửa thông tin phòng hiện có                                                                 |
| 3    | Xóa phòng                          | Admin               | Xóa phòng khỏi hệ thống                                                                    |

---

### 2.2 Entity Identification

| Entity           | Thuộc tính chính                                                                                              | Owned By         |
|------------------|---------------------------------------------------------------------------------------------------------------|------------------|
| **User**         | id (UUID), email, password, phone, fullName, gender, role (USER/ADMIN), enabled, createdAt                   | User Service     |
| **Room**         | id, roomNumber, pricePerNight, floor, description, roomType (STANDARD/DELUXE/SUITE/…), roomStatus (AVAILABLE/RESERVED), createdAt, updatedAt | Room Service |
| **RoomReservation** | id, roomId, bookingId, checkInDate, checkOutDate, status (ACTIVE/RELEASED)                               | Room Service     |
| **Image**        | id, url, roomId                                                                                                | Room Service     |
| **Booking**      | id, userId, roomId, checkInDate, checkOutDate, totalPrice, status (PENDING/CONFIRMED/CANCELLED/FAILED), sagaStatus, failureReason, createdAt, updatedAt | Booking Service |
| **OutboxEvent**  | id, bookingId, eventType, payload (JSON), status (PENDING/SENT), createdAt                                   | Booking Service  |
| **Payment**      | id, bookingId, userId, amount, status (PENDING/SUCCESS/FAILED/REFUNDED), provider, transactionId, txnRef, paymentUrl, createdAt, paidAt | Payment Service |

---

### 2.3 Service Candidate Identification

Các service được xác định dựa trên **Business Capability Decomposition** và **DDD Bounded Contexts**:

| Service Candidate    | Business Capability                           | DDD Bounded Context     | Lý do tách biệt                                          |
|----------------------|-----------------------------------------------|-------------------------|----------------------------------------------------------|
| **Auth Service**     | Xác thực, phát token, xác minh token          | Identity & Access       | Tách riêng security concerns ra khỏi user management    |
| **User Service**     | Quản lý profile, kiểm tra credential          | User Profile            | Dữ liệu người dùng thay đổi độc lập với auth           |
| **Room Service**     | Quản lý phòng, đặt trước & giải phóng phòng   | Room Inventory          | Domain phòng có lifecycle và trạng thái riêng            |
| **Booking Service**  | Đặt phòng, điều phối Saga                     | Booking & Reservation   | Core business — cần điều phối nhiều service              |
| **Payment Service**  | Xử lý thanh toán qua VNPay                    | Payment & Finance       | Tách biệt domain tài chính, dễ thay đổi payment provider|

---

## 3. 🔄 Service-Oriented Design

### 3.1 Service Inventory

| Service              | Responsibility                                              | Type            |
|----------------------|-------------------------------------------------------------|-----------------|
| **Auth Service**     | Đăng nhập, đăng ký (delegate), phát JWT, xác minh token, phát service token | Entity / Utility |
| **User Service**     | CRUD profile người dùng, xác thực credential               | Entity          |
| **Room Service**     | CRUD phòng, tìm kiếm, đặt trước & giải phóng qua Kafka     | Entity / Task   |
| **Booking Service**  | Tạo/sửa/hủy đặt phòng, điều phối Saga qua Kafka + Outbox  | Task / Process  |
| **Payment Service**  | Tạo URL thanh toán VNPay, xử lý callback, cập nhật booking | Entity / Task   |
| **API Gateway**      | Routing, xác thực JWT (forward to Auth Service), CORS       | Utility         |
| **Discovery Server** | Service registration & discovery (Eureka)                   | Infrastructure  |

---

### 3.2 Service Capabilities (Interface Design)

#### Auth Service (`/auth/**`)

| Capability                | Method | Endpoint              | Input                              | Output                          |
|---------------------------|--------|-----------------------|------------------------------------|---------------------------------|
| Đăng nhập                 | POST   | `/auth/login`         | `{ email, password }`             | JWT Token (string)              |
| Đăng ký                   | POST   | `/auth/register`      | `{ email, password, fullName, phone, gender }` | 200 OK (empty)   |
| Xác minh token            | POST   | `/auth/verify`        | Header: `Authorization: Bearer <token>` | `{ userId, email, roles, scopes }` |
| Phát service token        | POST   | `/auth/service-token` | `{ clientId, clientSecret, scope }` | `{ accessToken, tokenType, expiresIn, scope }` |

#### User Service (`/users/**`)

| Capability                | Method | Endpoint              | Input                              | Output                          |
|---------------------------|--------|-----------------------|------------------------------------|---------------------------------|
| Xem profile               | GET    | `/users/profile`      | Header: `X-Auth-User-Id`          | `UserResponse`                  |
| Cập nhật profile          | POST   | `/users/profile`      | `{ fullName, phone, gender }`     | 200 OK (empty)                  |
| Đăng ký user              | POST   | `/users/register`     | `{ email, password, fullName, phone, gender }` | 200 OK (empty)   |
| Kiểm tra credential       | POST   | `/users/check`        | `{ email, password }`             | `UserResponse`                  |

#### Room Service (`/rooms/**`)

| Capability                | Method | Endpoint              | Input                              | Output                          |
|---------------------------|--------|-----------------------|------------------------------------|---------------------------------|
| Lấy tất cả phòng         | GET    | `/rooms`              | `?page=0&size=10`                 | `Page<RoomResponse>`            |
| Lấy chi tiết phòng       | GET    | `/rooms/{id}`         | Path: `id`                        | `RoomResponse`                  |
| Tìm kiếm phòng            | POST   | `/rooms/search`       | `{ roomNumber, pricePerNight, floor, roomType }` | `Page<RoomResponse>` |
| Tạo phòng (Admin)        | POST   | `/rooms`              | `{ roomNumber, pricePerNight, floor, description, roomType, url[] }` | 200 OK |
| Cập nhật phòng (Admin)   | POST   | `/rooms/{id}`         | `{ roomNumber, pricePerNight, floor, description, roomType }` | 200 OK |
| Xóa phòng (Admin)        | DELETE | `/rooms/{id}`         | Path: `id`                        | 200 OK (empty)                  |

#### Booking Service (`/bookings/**`)

| Capability                | Method | Endpoint              | Input                              | Output                          |
|---------------------------|--------|-----------------------|------------------------------------|---------------------------------|
| Xem chi tiết booking     | GET    | `/bookings/{id}`      | Path: `id`, Header: Auth          | `BookingResponse`               |
| Xem booking của tôi      | GET    | `/bookings/my`        | `?page=0&size=10`, Header: Auth   | `Page<BookingResponse>`         |
| Tạo booking               | POST   | `/bookings`           | `{ roomId, checkInDate, checkOutDate, paymentMethod }` | 200 OK |
| Sửa booking               | POST   | `/bookings/{id}/modify` | `{ roomId, checkInDate, checkOutDate }` | 200 OK                |
| Hủy booking               | POST   | `/bookings/{id}/cancel` | Path: `id`, Header: Auth        | 200 OK (empty)                  |

#### Payment Service (`/payment/**`)

| Capability                | Method | Endpoint              | Input                              | Output                          |
|---------------------------|--------|-----------------------|------------------------------------|---------------------------------|
| Tạo URL thanh toán       | POST   | `/payment/checkout`   | `{ bookingId }`                   | VNPay Payment URL (string)      |
| Nhận callback VNPay      | GET    | `/payment/callback`   | VNPay query params                | 200 OK (empty)                  |

---

### 3.3 Service Interactions

#### Luồng đặt phòng hoàn chỉnh (Saga)

```mermaid
sequenceDiagram
    participant U as Guest
    participant GW as API Gateway
    participant AS as Auth Service
    participant BS as Booking Service
    participant KF as Kafka
    participant RS as Room Service
    participant PS as Payment Service
    participant VN as VNPay

    U->>GW: POST /bookings { roomId, checkIn, checkOut, paymentMethod }
    GW->>AS: POST /auth/verify (Bearer token)
    AS-->>GW: { userId, roles }
    GW->>BS: POST /bookings + X-Auth-User-Id header
    BS->>BS: Create Booking (status=PENDING, sagaStatus=STARTED)
    BS->>KF: Publish BOOKING_CREATED event
    BS-->>GW: 200 OK
    GW-->>U: 200 OK

    KF->>RS: Consume BOOKING_CREATED
    RS->>RS: Reserve room (roomStatus → RESERVED)
    RS->>KF: Publish ROOM_RESERVED event

    KF->>BS: Consume ROOM_RESERVED
    BS->>BS: Update sagaStatus → ROOM_RESERVED

    U->>GW: POST /payment/checkout { bookingId }
    GW->>PS: POST /payment/checkout
    PS->>PS: Create Payment record (PENDING)
    PS->>VN: Generate payment URL
    PS-->>GW: VNPay URL
    GW-->>U: VNPay URL

    U->>VN: Complete payment
    VN->>GW: GET /payment/callback (IPN)
    GW->>PS: GET /payment/callback
    PS->>PS: Verify & confirm payment (SUCCESS)
    PS->>KF: Publish PAYMENT_SUCCESS event

    KF->>BS: Consume PAYMENT_SUCCESS
    BS->>BS: Confirm booking → CONFIRMED, sagaStatus → COMPLETED
    BS->>KF: Publish BOOKING_CONFIRMED event

    KF->>RS: Consume BOOKING_CONFIRMED
    RS->>RS: Create RoomReservation record
```

#### Luồng xác thực và gateway routing

```mermaid
sequenceDiagram
    participant U as User/Admin
    participant GW as API Gateway
    participant AS as Auth Service
    participant US as User Service

    U->>GW: POST /auth/login { email, password }
    Note over GW: Public path — skip auth filter
    GW->>AS: Forward POST /auth/login
    AS->>US: POST /users/check { email, password }
    US-->>AS: UserResponse { id, email, role }
    AS->>AS: Generate JWT { sub: userId, roles: [ROLE_USER] }
    AS-->>GW: JWT Token (string)
    GW-->>U: JWT Token

    U->>GW: GET /bookings/my (Authorization: Bearer <token>)
    GW->>AS: POST /auth/verify (Authorization: Bearer <token>)
    AS-->>GW: { userId, email, roles: [ROLE_USER] }
    GW->>GW: Inject X-Auth-User-Id, X-Auth-Roles headers
    GW->>BS: GET /bookings/my + X-Auth-User-Id
    BS-->>GW: Page<BookingResponse>
    GW-->>U: Page<BookingResponse>
```

---

### 3.4 Data Ownership & Boundaries

| Data Entity          | Owner Service    | Access Pattern                                              |
|----------------------|------------------|-------------------------------------------------------------|
| User                 | User Service     | CRUD via REST API; Auth Service gọi `/users/check` để xác thực |
| Room                 | Room Service     | CRUD via REST API (admin); đặt/giải phóng qua Kafka events  |
| RoomReservation      | Room Service     | Tạo/xóa qua Kafka events (`BOOKING_CREATED`, `BOOKING_CONFIRMED`, `BOOKING_CANCELLED`) |
| Image                | Room Service     | CRUD kết hợp với Room (cascade)                             |
| Booking              | Booking Service  | CRUD via REST API; trạng thái Saga cập nhật qua Kafka events |
| OutboxEvent          | Booking Service  | Ghi trong transaction, đọc bởi OutboxRelay để publish Kafka |
| Payment              | Payment Service  | Tạo khi checkout, cập nhật khi VNPay callback              |

---

## 4. 📋 API Specifications

Xem chi tiết API trong file:
- [`frontend/API_DOCS.md`](../frontend/API_DOCS.md) — Đầy đủ request/response examples cho tất cả endpoints.

---

## 5. 🗄️ Data Model

### Auth Service — Không có database riêng
Auth Service sử dụng JWT stateless; gọi User Service để xác thực credential.

---

### User Service — Data Model

```
┌──────────────────────────┐
│           User           │
├──────────────────────────┤
│ id: UUID (PK)            │
│ email: VARCHAR (UNIQUE)  │
│ password: VARCHAR        │
│ phone: VARCHAR           │
│ fullName: VARCHAR        │
│ gender: VARCHAR          │
│ role: ENUM(USER, ADMIN)  │
│ enabled: BOOLEAN         │
│ createdAt: DATETIME      │
└──────────────────────────┘
```

---

### Room Service — Data Model

```
┌─────────────────────────────────┐        ┌──────────────────────────────┐
│              Room               │        │            Image             │
├─────────────────────────────────┤        ├──────────────────────────────┤
│ id: BIGINT (PK, AUTO_INCREMENT) │        │ id: BIGINT (PK)              │
│ roomNumber: VARCHAR             │        │ url: TEXT                    │
│ pricePerNight: DOUBLE           │        │ room_id: BIGINT (FK → Room)  │
│ floor: INT                      │        └──────────────────────────────┘
│ description: TEXT               │
│ roomType: ENUM(STANDARD,        │        ┌──────────────────────────────┐
│   DELUXE, SUITE, VIP…)         │        │       RoomReservation        │
│ roomStatus: ENUM(AVAILABLE,     │        ├──────────────────────────────┤
│   RESERVED)                     │        │ id: BIGINT (PK)              │
│ createdAt: DATETIME             │        │ roomId: BIGINT               │
│ updatedAt: DATETIME             │        │ bookingId: BIGINT            │
└─────────────────────────────────┘        │ checkInDate: DATE            │
                                           │ checkOutDate: DATE           │
┌─────────────────────────────────┐        │ status: ENUM(ACTIVE,         │
│         ProcessedEvent          │        │   RELEASED)                  │
├─────────────────────────────────┤        └──────────────────────────────┘
│ eventId: VARCHAR (PK)           │
│ processedAt: DATETIME           │
└─────────────────────────────────┘
```

---

### Booking Service — Data Model

```
┌───────────────────────────────────────┐        ┌───────────────────────────────┐
│               Booking                 │        │          OutboxEvent          │
├───────────────────────────────────────┤        ├───────────────────────────────┤
│ id: BIGINT (PK, AUTO_INCREMENT)       │        │ id: BIGINT (PK)               │
│ userId: VARCHAR                       │        │ bookingId: BIGINT             │
│ roomId: BIGINT                        │        │ eventType: VARCHAR            │
│ checkInDate: DATE                     │        │ payload: TEXT (JSON)          │
│ checkOutDate: DATE                    │        │ status: ENUM(PENDING, SENT)   │
│ totalPrice: DOUBLE                    │        │ createdAt: DATETIME           │
│ status: ENUM(PENDING,                 │        └───────────────────────────────┘
│   CONFIRMED, CANCELLED, FAILED)       │
│ sagaStatus: ENUM(STARTED,             │
│   ROOM_RESERVED, PAYMENT_DONE,        │
│   COMPLETED, MODIFY_STARTED,          │
│   NEW_ROOM_RESERVED, OLD_ROOM_RELEASED│
│   ROOM_RELEASED, MODIFY_COMPLETED,    │
│   MODIFY_FAILED, CANCEL_STARTED,      │
│   CANCEL_COMPLETED, CANCEL_FAILED,    │
│   COMPENSATING, COMPENSATED, FAILED)  │
│ failureReason: VARCHAR                │
│ pendingRoomId: BIGINT (nullable)      │
│ pendingCheckInDate: DATE (nullable)   │
│ pendingCheckOutDate: DATE (nullable)  │
│ pendingTotalPrice: DOUBLE (nullable)  │
│ createdAt: DATETIME                   │
│ updatedAt: DATETIME                   │
└───────────────────────────────────────┘
```

---

### Payment Service — Data Model

```
┌───────────────────────────────────────┐
│               Payment                 │
├───────────────────────────────────────┤
│ id: BIGINT (PK, AUTO_INCREMENT)       │
│ bookingId: BIGINT (UNIQUE with id)    │
│ userId: VARCHAR                       │
│ amount: DOUBLE                        │
│ status: ENUM(PENDING, SUCCESS,        │
│   FAILED, REFUNDED)                   │
│ provider: VARCHAR (e.g., VNPAY)       │
│ transactionId: VARCHAR                │
│ txnRef: VARCHAR                       │
│ paymentUrl: TEXT                      │
│ createdAt: DATETIME                   │
│ paidAt: DATETIME (nullable)           │
└───────────────────────────────────────┘
```

---

## 6. Kafka Topics & Event Design

| Topic                  | Producer         | Consumer(s)                     | Trigger                              |
|------------------------|------------------|---------------------------------|--------------------------------------|
| `booking-created`      | Booking Service  | Room Service, Payment Service   | Khi guest tạo booking mới            |
| `booking-cancelled`    | Booking Service  | Room Service, Payment Service   | Khi saga cần rollback / guest hủy   |
| `booking-confirmed`    | Booking Service  | Room Service                    | Khi payment thành công              |
| `booking-modify`       | Booking Service  | Room Service                    | Khi guest yêu cầu sửa booking       |
| `room-reserved`        | Room Service     | Booking Service                 | Khi phòng được đặt trước thành công |
| `room-reserve-failed`  | Room Service     | Booking Service                 | Khi đặt phòng thất bại              |
| `room-released`        | Room Service     | Booking Service                 | Khi phòng được giải phóng thành công|
| `room-release-failed`  | Room Service     | Booking Service                 | Khi giải phóng phòng thất bại       |
| `payment-success`      | Payment Service  | Booking Service                 | Khi VNPay xác nhận giao dịch thành công |
| `payment-failed`       | Payment Service  | Booking Service                 | Khi giao dịch thanh toán thất bại   |

---

## 7. ❗ Non-Functional Requirements

| Yêu cầu           | Mô tả                                                                                              |
|-------------------|----------------------------------------------------------------------------------------------------|
| **Performance**   | Response time < 500ms cho các API đọc (tìm kiếm phòng, xem booking); < 2s cho các API ghi         |
| **Scalability**   | Mỗi service có thể scale độc lập theo nhu cầu; Kafka hỗ trợ xử lý song song với nhiều partition    |
| **Availability**  | 99.9% uptime cho các service core (Auth, Room, Booking); Kafka đảm bảo message không bị mất       |
| **Security**      | JWT authentication, HTTPS, CORS chỉ cho phép từ frontend domain, không hardcode secrets           |
| **Consistency**   | Eventual consistency thông qua Saga Pattern; Outbox Pattern đảm bảo không mất event Kafka         |
| **Fault Tolerance**| Circuit Breaker (Resilience4j) cho Auth→User call; Retry mechanism; Idempotent Kafka consumers    |
| **Maintainability**| Code organization theo package (controller/service/repository/model); mỗi service độc lập deploy  |
| **Observability** | Kafka UI (port 8085) để monitor Kafka messages; structured logging (SLF4J) trong tất cả services  |