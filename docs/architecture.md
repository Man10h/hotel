# 🏗️ System Architecture — Hotel Booking System

## 1. Overview

Hệ thống **Hotel Booking** là một nền tảng đặt phòng khách sạn trực tuyến được xây dựng theo kiến trúc microservices. Hệ thống cho phép khách hàng tìm kiếm, đặt phòng, thanh toán và quản lý lịch đặt phòng một cách linh hoạt, đảm bảo tính độc lập và khả năng mở rộng của từng nghiệp vụ.

- **Vấn đề giải quyết**: Quản lý quy trình đặt phòng khách sạn có tính nhất quán dữ liệu cao, hỗ trợ thanh toán trực tuyến và đảm bảo phòng không bị đặt trùng.
- **Người dùng mục tiêu**: Khách hàng đặt phòng (ROLE_USER) và quản trị viên khách sạn (ROLE_ADMIN).
- **Thuộc tính chất lượng chính**: Tính nhất quán dữ liệu phân tán (Saga Pattern), khả năng mở rộng độc lập từng service, khả năng chịu lỗi (Circuit Breaker, Retry).

---

## 2. Architecture Style

- [x] Microservices
- [x] API Gateway pattern
- [x] Event-driven / Message queue (Apache Kafka)
- [ ] CQRS / Event Sourcing
- [x] Database per service (MySQL — mỗi service có schema riêng)
- [x] Saga pattern (Choreography-based Saga với Outbox Pattern)
- [x] Service Discovery (Netflix Eureka)
- [x] Circuit Breaker / Retry (Resilience4j)

---

## 3. System Components

| Component              | Responsibility                                              | Tech Stack                              | Port  |
|------------------------|-------------------------------------------------------------|-----------------------------------------|-------|
| **Frontend**           | Giao diện người dùng — tìm kiếm phòng, đặt & thanh toán   | React + TypeScript + Vite + TailwindCSS | 3000  |
| **API Gateway**        | Routing, xác thực JWT, CORS, load balancing                | Spring Cloud Gateway + WebFlux          | 8080  |
| **Discovery Server**   | Service registry & discovery                               | Spring Cloud Netflix Eureka             | 8761  |
| **Auth Service**       | Xác thực, phát JWT, xác minh token                        | Spring Boot + JJWT + Resilience4j       | 8000  |
| **User Service**       | Quản lý thông tin người dùng, xác thực credential          | Spring Boot + Spring Security           | 8001  |
| **Room Service**       | Quản lý phòng, tìm kiếm, đặt trước & giải phóng phòng     | Spring Boot + JPA + Kafka               | 8002  |
| **Booking Service**    | Quản lý đặt phòng, điều phối Saga                          | Spring Boot + JPA + Kafka               | 8003  |
| **Payment Service**    | Xử lý thanh toán qua VNPay                                 | Spring Boot + JPA + Kafka               | 8004  |
| **MySQL**              | Cơ sở dữ liệu quan hệ — 4 schema riêng biệt               | MySQL 8.0                               | 3306  |
| **Apache Kafka**       | Message broker cho giao tiếp bất đồng bộ giữa services    | Confluent Kafka 7.5.0                   | 9092  |
| **Zookeeper**          | Coordination service cho Kafka                             | Confluent Zookeeper 7.5.0               | 2181  |

---

## 4. Communication Patterns

### Đồng bộ (Synchronous)
- **Frontend → Gateway**: REST API qua HTTP.
- **Gateway → Auth Service**: REST (HTTP) để xác minh JWT token trước khi forward request.
- **Auth Service → User Service**: REST (HTTP) để kiểm tra credential khi đăng nhập.
- **Payment Service → Auth Service**: REST (HTTP) để lấy service token.
- **Payment Service → Booking Service (qua Gateway)**: REST để cập nhật trạng thái booking.

### Bất đồng bộ (Asynchronous)
- **Booking Service → Room Service**: Kafka topics (`booking-created`, `booking-cancelled`, `booking-confirmed`, `booking-modify`).
- **Room Service → Booking Service**: Kafka topics (`room-reserved`, `room-reserve-failed`, `room-released`, `room-release-failed`).
- **Booking Service → Payment Service**: Kafka topics (`booking-created`, `booking-cancelled`, `booking-confirmed`).
- **Payment Service → Booking Service**: Kafka topics (`payment-success`, `payment-failed`).

### Service Discovery
- Tất cả services đăng ký với **Eureka Discovery Server**.
- API Gateway sử dụng load-balanced URI (`lb://service-name`) để định tuyến.

### Inter-service Communication Matrix

| From → To          | Gateway | Auth Service | User Service | Room Service | Booking Service | Payment Service | Kafka   |
|--------------------|---------|--------------|--------------|--------------|-----------------|-----------------|---------|
| **Frontend**       | REST    |              |              |              |                 |                 |         |
| **Gateway**        |         | REST (verify)|              | forward      | forward         | forward         |         |
| **Auth Service**   |         |              | REST (check) |              |                 |                 |         |
| **Booking Service**|         |              |              |              |                 |                 | Produce |
| **Room Service**   |         |              |              |              |                 |                 | Produce |
| **Payment Service**| REST    | REST (token) |              |              | REST (confirm)  |                 | Produce |

---

## 5. Data Flow

### Luồng đặt phòng (Happy Path)

```
User → Frontend → Gateway → Booking Service
  Booking Service → Kafka: BOOKING_CREATED
  Room Service ← Kafka: BOOKING_CREATED → Reserve room
  Room Service → Kafka: ROOM_RESERVED
  Booking Service ← Kafka: ROOM_RESERVED → Update saga status
  User → Payment Service: POST /payment/checkout → VNPay URL
  VNPay → Payment Service: callback
  Payment Service → Kafka: PAYMENT_SUCCESS
  Booking Service ← Kafka: PAYMENT_SUCCESS → Confirm booking
  Booking Service → Kafka: BOOKING_CONFIRMED
  Room Service ← Kafka: BOOKING_CONFIRMED → Finalize reservation
```

### Luồng xác thực

```
User → Frontend → Gateway: POST /auth/login { email, password }
  Gateway → Auth Service: forward
  Auth Service → User Service: POST /users/check
  User Service → Auth Service: UserResponse
  Auth Service → Frontend: JWT Token

--- Subsequent requests ---
User → Frontend → Gateway: any protected request + Bearer token
  Gateway → Auth Service: POST /auth/verify + Bearer token
  Auth Service → Gateway: ClaimsResponse { userId, roles, scopes }
  Gateway → Backend Service: forward + X-Auth-User-Id, X-Auth-Roles headers
```

---

## 6. Architecture Diagram

```mermaid
graph TB
    U([👤 User/Admin]) --> FE[Frontend<br/>React + Vite<br/>:3000]
    FE -->|REST| GW[API Gateway<br/>Spring Cloud Gateway<br/>:8080]

    GW -->|lb://auth-service| AS[Auth Service<br/>Spring Boot<br/>:8000]
    GW -->|lb://user-service| US[User Service<br/>Spring Boot<br/>:8001]
    GW -->|lb://room-service| RS[Room Service<br/>Spring Boot<br/>:8002]
    GW -->|lb://booking-service| BS[Booking Service<br/>Spring Boot<br/>:8003]
    GW -->|lb://payment-service| PS[Payment Service<br/>Spring Boot<br/>:8004]

    AS -->|REST| US
    PS -->|REST| AS
    PS -->|REST via Gateway| BS

    BS <-->|Kafka| KF[(Apache Kafka<br/>:9092)]
    RS <-->|Kafka| KF
    PS <-->|Kafka| KF

    AS --> DB1[(user_service<br/>MySQL)]
    US --> DB1
    RS --> DB2[(room_service<br/>MySQL)]
    BS --> DB3[(booking_service<br/>MySQL)]
    PS --> DB4[(payment_service<br/>MySQL)]

    DS[Eureka Discovery<br/>:8761] -.->|Registry| AS
    DS -.->|Registry| US
    DS -.->|Registry| RS
    DS -.->|Registry| BS
    DS -.->|Registry| PS
    DS -.->|Registry| GW

    PS -->|HTTPS| VN[VNPay<br/>Payment Gateway]

    style GW fill:#4A90D9,color:#fff
    style KF fill:#E8A838,color:#fff
    style DS fill:#6AB187,color:#fff
    style DB1 fill:#9B59B6,color:#fff
    style DB2 fill:#9B59B6,color:#fff
    style DB3 fill:#9B59B6,color:#fff
    style DB4 fill:#9B59B6,color:#fff
```

---

## 7. Saga Pattern — Booking Flow

Hệ thống sử dụng **Choreography-based Saga** kết hợp **Outbox Pattern** để đảm bảo tính nhất quán phân tán:

```mermaid
sequenceDiagram
    participant BS as Booking Service
    participant KF as Kafka
    participant RS as Room Service
    participant PS as Payment Service
    participant VN as VNPay

    BS->>BS: Create Booking (STARTED)
    BS->>KF: BOOKING_CREATED event
    KF->>RS: Reserve room
    RS->>KF: ROOM_RESERVED event
    KF->>BS: Update → ROOM_RESERVED

    Note over BS,PS: User initiates checkout
    BS->>PS: (User calls checkout)
    PS->>VN: Create payment URL
    VN-->>PS: Payment callback
    PS->>KF: PAYMENT_SUCCESS event
    KF->>BS: Update → PAYMENT_DONE → CONFIRMED
    BS->>KF: BOOKING_CONFIRMED event
    KF->>RS: Confirm reservation
```

**Compensation Flow (khi thất bại)**:
- Nếu room reservation thất bại → Booking bị hủy (COMPENSATED).
- Nếu payment thất bại → Saga bắt đầu bù trừ, gửi `BOOKING_CANCELLED` để giải phóng phòng.

---

## 8. Deployment

- Tất cả services được container hóa với **Docker**.
- Orchestrated bằng **Docker Compose**.
- Khởi động toàn hệ thống bằng một lệnh: `docker compose up --build`.

### Database Schemas

| Schema             | Owned By         |
|--------------------|------------------|
| `user_service`     | User Service     |
| `room_service`     | Room Service     |
| `booking_service`  | Booking Service  |
| `payment_service`  | Payment Service  |

### Environment Variables quan trọng

| Variable                          | Service          | Mô tả                         |
|-----------------------------------|------------------|-------------------------------|
| `JWT_SECRET`                      | User Service     | Khóa ký JWT                   |
| `EUREKA_CLIENT_SERVICE_DEFAULT_ZONE` | Tất cả services | Địa chỉ Eureka                |
| `KAFKA_SERVERS`                   | Room, Booking, Payment | Kafka bootstrap servers |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` | Payment Service | Cấu hình VNPay            |
| `VITE_API_BASE_URL`               | Frontend         | Gateway URL cho Frontend      |

---

## 9. Scalability & Fault Tolerance

### Khả năng mở rộng
- Mỗi microservice có thể **scale độc lập** bằng cách tăng số replica trong Docker Compose.
- **Eureka Discovery** + **Spring Cloud Load Balancer** tự động phân phối traffic.
- Kafka partition cho phép **parallel processing** sự kiện.

### Khả năng chịu lỗi
- **Circuit Breaker** (Resilience4j): Auth Service sử dụng CB khi gọi User Service — nếu User Service down, Auth Service trả lỗi ngay thay vì block.
- **Retry** (Resilience4j): Tự động thử lại các lệnh gọi HTTP bị lỗi tạm thời.
- **Outbox Pattern**: Booking Service lưu event vào `outbox` trong cùng transaction với nghiệp vụ, đảm bảo event không bị mất kể cả khi Kafka tạm thời không khả dụng.
- **Idempotent consumers**: Room Service kiểm tra `ProcessedEvent` để bỏ qua event trùng lặp.
- **Kafka**: Tin nhắn được persist — nếu consumer tạm thời down, message sẽ được xử lý khi consumer khôi phục.

### Nhất quán dữ liệu
- Dữ liệu được duy trì nhất quán **cuối cùng (eventual consistency)** thông qua Saga.
- Mỗi service chỉ được truy cập database của chính mình; không có shared database.
- Cross-service queries được thực hiện qua REST API hoặc event (không join database trực tiếp).