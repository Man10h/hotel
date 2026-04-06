# 🏨 Hotel Booking System — Microservices

Hệ thống đặt phòng khách sạn trực tuyến được xây dựng theo kiến trúc **microservices**, hỗ trợ tìm kiếm phòng, đặt phòng, thanh toán qua VNPay và quản lý lịch đặt phòng theo thời gian thực.

---

## 👥 Thành viên nhóm

| Họ tên | MSSV | Vai trò | Đóng góp |
|--------|------|---------|----------|
| Nguyễn Đức Mạnh    | B22DCCN521  | Trưởng nhóm     | Room Service, Booking Service, Payment Service, Orchestration     |
| Nguyễn Quốc Tuấn    | B22DCCN761  | Thành viên     | Auth Service, Discovery Server, Doc    |
| Vũ Thành Nam    | B22DCCN569  | Thành viên     | FE, User Service, API Gateway     |

---

## 📁 Cấu trúc dự án

```
mid-project/
├── README.md
├── .env.example                     # Template biến môi trường
├── docker-compose.yml               # Khởi chạy toàn hệ thống
├── Makefile                         # Các lệnh phổ biến
│
├── docs/                            # 📖 Tài liệu
│   ├── analysis-and-design.md       # Phân tích & thiết kế hệ thống
│   ├── architecture.md              # Kiến trúc tổng thể
│   └── api-specs/                   # OpenAPI 3.0 specifications
│       ├── authservice.yml          # Auth Service API
│       ├── userservice.yml          # User Service API
│       ├── roomservice.yml          # Room Service API
│       ├── bookingservice.yml       # Booking Service API
│       └── paymentservice.yml       # Payment Service API
│
├── frontend/                        # 🖥️ React + TypeScript + Vite
│
├── gateway/                         # 🚪 Spring Cloud Gateway
│
└── services/                        # ⚙️ Backend microservices
    ├── authservice/                  # Xác thực & JWT — :8000
    ├── userservice/                  # Quản lý người dùng — :8001
    ├── roomservice/                  # Quản lý phòng — :8002
    ├── bookingservice/               # Đặt phòng & Saga — :8003
    ├── paymentservice/               # Thanh toán VNPay — :8004
    └── discoveryserver/              # Eureka Registry — :8761
```

---

## 🏗️ Kiến trúc hệ thống

```mermaid
graph TB
    U([👤 User / Admin]) --> FE[Frontend\nReact + Vite\n:3000]
    FE -->|REST| GW[API Gateway\nSpring Cloud Gateway\n:8080]

    GW -->|lb://auth-service| AS[Auth Service\n:8000]
    GW -->|lb://user-service| US[User Service\n:8001]
    GW -->|lb://room-service| RS[Room Service\n:8002]
    GW -->|lb://booking-service| BS[Booking Service\n:8003]
    GW -->|lb://payment-service| PS[Payment Service\n:8004]

    AS -->|REST| US
    PS -->|REST| AS
    PS -->|REST via Gateway| BS

    BS <-->|Kafka| KF[(Apache Kafka\n:9092)]
    RS <-->|Kafka| KF
    PS <-->|Kafka| KF

    AS --> DB1[(user_service\nMySQL)]
    US --> DB1
    RS --> DB2[(room_service\nMySQL)]
    BS --> DB3[(booking_service\nMySQL)]
    PS --> DB4[(payment_service\nMySQL)]

    DS[Eureka\n:8761] -.->|Registry| GW & AS & US & RS & BS & PS

    PS -->|HTTPS| VN[VNPay]

    style GW fill:#4A90D9,color:#fff
    style KF fill:#E8A838,color:#fff
    style DS fill:#6AB187,color:#fff
```

### Các thành phần

| Service | Trách nhiệm | Tech Stack | Port |
|---------|-------------|------------|------|
| **Frontend** | Giao diện người dùng | React + TypeScript + Vite + TailwindCSS | 3000 |
| **API Gateway** | Routing, xác thực JWT, CORS | Spring Cloud Gateway | 8080 |
| **Auth Service** | Đăng nhập, đăng ký, phát & xác minh JWT | Spring Boot + JJWT + Resilience4j | 8000 |
| **User Service** | Quản lý profile người dùng | Spring Boot + Spring Security | 8001 |
| **Room Service** | Quản lý phòng, tìm kiếm, đặt/giải phóng | Spring Boot + JPA + Kafka | 8002 |
| **Booking Service** | Quản lý đặt phòng, điều phối Saga | Spring Boot + JPA + Kafka | 8003 |
| **Payment Service** | Thanh toán qua VNPay | Spring Boot + JPA + Kafka | 8004 |
| **Discovery Server** | Service registry (Eureka) | Spring Cloud Netflix Eureka | 8761 |
| **MySQL** | CSDL quan hệ — 4 schema riêng biệt | MySQL 8.0 | 3306 |
| **Apache Kafka** | Message broker bất đồng bộ | Confluent Kafka 7.5.0 | 9092 |

---

## 🚀 Hướng dẫn khởi chạy

### Yêu cầu

- [Docker Desktop](https://docs.docker.com/get-docker/) (bao gồm Docker Compose)
- [Git](https://git-scm.com/)
- Java 21+ (để dev local từng service)

### Quick Start

```bash
# 1. Clone repository
git clone https://github.com/man10h/mid-project-521569761.git
cd mid-project-521569761

# 2. Tạo file .env
cp .env.example .env
# Chỉnh sửa .env với các giá trị phù hợp (xem bảng biến môi trường bên dưới)

# 3. Khởi chạy toàn bộ hệ thống
docker compose up --build

# 4. Kiểm tra các service
curl http://localhost:8761          # Eureka Dashboard
curl http://localhost:8080/auth/health  # Gateway → Auth Service
curl http://localhost:3000          # Frontend
```

### Dùng Makefile

```bash
make help        # Xem tất cả lệnh
make init        # Tạo .env và build
make up          # Khởi chạy (foreground)
make up-d        # Khởi chạy (background)
make down        # Dừng tất cả
make logs        # Xem log realtime
make status      # Xem trạng thái các container
make clean       # Xóa container, volume, image
```

---

## 🔀 Luồng nghiệp vụ chính

### Luồng đặt phòng (Choreography-based Saga)

```
User → POST /bookings → Booking Service
  Booking Service → Kafka: BOOKING_CREATED
  Room Service    ← Kafka: BOOKING_CREATED → Reserve room
  Room Service    → Kafka: ROOM_RESERVED
  Booking Service ← Kafka: ROOM_RESERVED → Update trạng thái

User → POST /payment/checkout → Payment Service → URL VNPay
VNPay → GET /payment/callback → Payment Service
  Payment Service → Kafka: PAYMENT_SUCCESS
  Booking Service ← Kafka: PAYMENT_SUCCESS → CONFIRMED
  Booking Service → Kafka: BOOKING_CONFIRMED
  Room Service    ← Kafka: BOOKING_CONFIRMED → Finalize
```

### Luồng xác thực

```
POST /auth/login { email, password }
  → Gateway → Auth Service → User Service (kiểm tra credential)
  ← JWT Token

Mọi request tiếp theo + Bearer token
  → Gateway → Auth Service: POST /auth/verify
  ← ClaimsResponse { userId, roles }
  → Forward request + headers X-Auth-User-Id, X-Auth-Roles
```

---

## 🌐 API Endpoints tổng quan

| Service | Endpoint | Mô tả | Auth |
|---------|----------|-------|------|
| **Auth** | `POST /auth/login` | Đăng nhập, nhận JWT | ❌ |
| **Auth** | `POST /auth/register` | Đăng ký tài khoản | ❌ |
| **Auth** | `POST /auth/verify` | Xác minh JWT (internal) | ✅ |
| **User** | `GET /users/profile` | Xem profile | ✅ |
| **User** | `POST /users/profile` | Cập nhật profile | ✅ |
| **Room** | `GET /rooms` | Danh sách phòng | ❌ |
| **Room** | `POST /rooms/search` | Tìm kiếm phòng | ❌ |
| **Room** | `GET /rooms/{id}` | Chi tiết phòng | ❌ |
| **Room** | `POST /rooms` | Tạo phòng mới | ✅ Admin |
| **Booking** | `POST /bookings` | Tạo đặt phòng | ✅ |
| **Booking** | `GET /bookings/my` | Lịch đặt phòng của tôi | ✅ |
| **Booking** | `POST /bookings/{id}/cancel` | Hủy đặt phòng | ✅ |
| **Payment** | `POST /payment/checkout` | Khởi tạo thanh toán VNPay | ✅ |
| **Payment** | `GET /payment/callback` | Callback từ VNPay | ❌ |

> 📄 Chi tiết đầy đủ: [`docs/api-specs/`](docs/api-specs/)

---

## ⚙️ Biến môi trường quan trọng

| Biến | Service | Mô tả |
|------|---------|-------|
| `JWT_SECRET` | Auth Service | Khóa ký JWT |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | Tất cả | Địa chỉ Eureka Server |
| `KAFKA_BOOTSTRAP_SERVERS` | Room, Booking, Payment | Kafka broker |
| `SPRING_DATASOURCE_URL` | Tất cả service | JDBC connection string |
| `VNPAY_TMN_CODE` | Payment Service | Mã merchant VNPay |
| `VNPAY_HASH_SECRET` | Payment Service | Khóa bí mật VNPay |
| `VITE_API_BASE_URL` | Frontend | URL gateway cho frontend |

Xem đầy đủ tại [`.env.example`](.env.example).

---

## 📋 Kafka Topics

| Topic | Producer | Consumer | Mô tả |
|-------|----------|----------|-------|
| `booking-created` | Booking | Room, Payment | Booking mới được tạo |
| `booking-confirmed` | Booking | Room | Booking được xác nhận |
| `booking-cancelled` | Booking | Room, Payment | Booking bị hủy |
| `booking-modify` | Booking | Room | Yêu cầu sửa booking |
| `room-reserved` | Room | Booking | Phòng đã được giữ |
| `room-reserve-failed` | Room | Booking | Giữ phòng thất bại |
| `room-released` | Room | Booking | Phòng đã được giải phóng |
| `payment-success` | Payment | Booking | Thanh toán thành công |
| `payment-failed` | Payment | Booking | Thanh toán thất bại |

---

## 📖 Tài liệu

| Tài liệu | Mô tả |
|----------|-------|
| [`docs/architecture.md`](docs/architecture.md) | Kiến trúc tổng thể, Saga pattern, Data flow |
| [`docs/analysis-and-design.md`](docs/analysis-and-design.md) | Phân tích nghiệp vụ, thiết kế database |
| [`docs/api-specs/authservice.yml`](docs/api-specs/authservice.yml) | OpenAPI spec — Auth Service |
| [`docs/api-specs/userservice.yml`](docs/api-specs/userservice.yml) | OpenAPI spec — User Service |
| [`docs/api-specs/roomservice.yml`](docs/api-specs/roomservice.yml) | OpenAPI spec — Room Service |
| [`docs/api-specs/bookingservie.yml`](docs/api-specs/bookingservie.yml) | OpenAPI spec — Booking Service |
| [`docs/api-specs/paymentservice.yml`](docs/api-specs/paymentservice.yml) | OpenAPI spec — Payment Service |
