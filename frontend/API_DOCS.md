# API Documentation

## Overview

- Gateway base URL: `http://localhost:8080`
- Public gateway routes:
  - `POST /auth/login`
  - `POST /auth/register`
  - `POST /auth/verify`
  - `POST /users/register`
  - `POST /users/check`
  - `GET /rooms`
  - `GET /rooms/{id}`
  - `POST /rooms/search` for filter
- All other business APIs require header:

```http
Authorization: Bearer <jwt-token>
```

- Date format used in request bodies: `yyyy-MM-dd`

## Common Error Body

Many services currently return an error payload with this shape:

```json
{
  "message": "Error message",
  "reason": "BAD_REQUEST",
  "code": 400
}
```

Note: several exception handlers in the current code return `HTTP 200` with the error body above, while the real business error code is stored in `code`.

## Auth API

### POST `/auth/login`

- Auth required: No
- Request body:

```json
{
  "email": "user@example.com",
  "password": "123456"
}
```

- Response `200 OK`

```json
"<jwt-token>"
```

### POST `/auth/register`

- Auth required: No
- Request body:

```json
{
  "email": "user@example.com",
  "password": "123456",
  "fullName": "Nguyen Van A",
  "phone": "0900000000",
  "gender": "MALE"
}
```

- Response `200 OK`
- Response body: empty

### POST `/auth/verify`

- Auth required: No
- Headers:

```http
Authorization: Bearer <jwt-token>
```

- Request body: none
- Response `200 OK`

```json
{
  "userId": "uuid-or-user-id",
  "email": "user@example.com",
  "roles": ["ROLE_USER"]
}
```

## User API

### POST `/users/register`

- Auth required: No
- Request body:

```json
{
  "email": "user@example.com",
  "password": "123456",
  "fullName": "Nguyen Van A",
  "phone": "0900000000",
  "gender": "MALE"
}
```

- Response `200 OK`
- Response body: empty

### POST `/users/check`

- Auth required: No
- Request body:

```json
{
  "email": "user@example.com",
  "password": "123456"
}
```

- Response `200 OK`

```json
{
  "id": "uuid-or-user-id",
  "email": "user@example.com",
  "password": null,
  "phone": "0900000000",
  "fullName": "Nguyen Van A",
  "enabled": true,
  "role": "USER"
}
```

### GET `/users/profile`

- Auth required: Yes
- Request body: none
- Request params: none
- Response `200 OK`

```json
{
  "id": "uuid-or-user-id",
  "email": "user@example.com",
  "password": null,
  "phone": "0900000000",
  "fullName": "Nguyen Van A",
  "enabled": true,
  "role": "USER"
}
```

### POST `/users/profile`

- Auth required: Yes
- Request body:

```json
{
  "fullName": "Nguyen Van B",
  "phone": "0911111111",
  "gender": "FEMALE"
}
```

- Response `200 OK`
- Response body: empty

## Room API

### GET `/rooms`

- Auth required: No
- Request params:
  - `page` default `0`
  - `size` default `10`
- Request body: none
- Response `200 OK`

```json
{
  "content": [
    {
      "id": 1,
      "roomNumber": "A101",
      "pricePerNight": 500000.0,
      "floor": 1,
      "description": "Standard room",
      "roomType": "STANDARD",
      "roomStatus": "AVAILABLE",
      "createdAt": "2026-04-04T10:00:00",
      "updateAt": "2026-04-04T10:00:00",
      "url": ["https://example.com/room-1.jpg"]
    }
  ],
  "pageable": {},
  "totalElements": 1,
  "totalPages": 1,
  "size": 10,
  "number": 0
}
```

### GET `/rooms/{id}`

- Auth required: No
- Path params:
  - `id`: room id
- Request body: none
- Response `200 OK`

```json
{
  "id": 1,
  "roomNumber": "A101",
  "pricePerNight": 500000.0,
  "floor": 1,
  "description": "Standard room",
  "roomType": "STANDARD",
  "roomStatus": "AVAILABLE",
  "createdAt": "2026-04-04T10:00:00",
  "updateAt": "2026-04-04T10:00:00",
  "url": ["https://example.com/room-1.jpg"]
}
```

### POST `/rooms/search`

- Auth required: No
- Request params:
  - `page` default `0`
  - `size` default `10`
- Request body:

```json
{
  "roomNumber": "A101",
  "pricePerNight": 500000.0,
  "floor": 1,
  "roomType": "STANDARD"
}
```

- Response `200 OK`
- Response body: Spring Page of `RoomResponse` with the same item shape as `GET /rooms`

### POST `/rooms`

- Auth required: Yes
- Request body:

```json
{
  "roomNumber": "A101",
  "pricePerNight": 500000.0,
  "floor": 1,
  "description": "Standard room",
  "roomType": "STANDARD",
  "url": ["https://example.com/room-1.jpg"]
}
```

- Response `200 OK`
- Response body: empty

### POST `/rooms/{id}`

- Auth required: Yes
- Path params:
  - `id`: room id
- Request body:

```json
{
  "roomNumber": "A102",
  "pricePerNight": 600000.0,
  "floor": 1,
  "description": "Updated room",
  "roomType": "DELUXE"
}
```

- Response `200 OK`
- Response body: empty

### DELETE `/rooms/{id}`

- Auth required: Yes
- Path params:
  - `id`: room id
- Request body: none
- Response `200 OK`
- Response body: empty

## Booking API

### GET `/bookings/{id}`

- Auth required: Yes
- Path params:
  - `id`: booking id
- Request body: none
- Response `200 OK`

```json
{
  "id": 10,
  "userId": "uuid-or-user-id",
  "roomResponse": {
    "id": 1,
    "roomNumber": "A101",
    "pricePerNight": 500000.0,
    "floor": 1,
    "description": "Standard room",
    "roomType": "STANDARD",
    "roomStatus": "AVAILABLE",
    "createdAt": "2026-04-04T10:00:00",
    "updateAt": "2026-04-04T10:00:00",
    "url": ["https://example.com/room-1.jpg"]
  },
  "checkInDate": "2026-04-10",
  "checkOutDate": "2026-04-12",
  "totalPrice": 1000000.0,
  "status": "PENDING",
  "sagaStatus": "ROOM_RESERVED",
  "failureReason": null,
  "createdAt": "2026-04-04T10:00:00",
  "updatedAt": "2026-04-04T10:00:00"
}
```

### GET `/bookings/my`

- Auth required: Yes
- Request params:
  - `page` default `0`
  - `size` default `10`
- Request body: none
- Response `200 OK`
- Response body: Spring Page of `BookingResponse`

### POST `/bookings`

- Auth required: Yes
- Request body:

```json
{
  "roomId": 1,
  "checkInDate": "2026-04-10",
  "checkOutDate": "2026-04-12",
  "paymentMethod": "VNPAY"
}
```

- Response `200 OK`
- Response body: empty

### POST `/bookings/{id}/modify`

- Auth required: Yes
- Path params:
  - `id`: booking id
- Request body:

```json
{
  "roomId": 2,
  "checkInDate": "2026-04-11",
  "checkOutDate": "2026-04-13"
}
```

- Response `200 OK`
- Response body: empty

### POST `/bookings/{id}/cancel`

- Auth required: Yes
- Path params:
  - `id`: booking id
- Request body: none
- Response `200 OK`
- Response body: empty

## Payment API

### POST `/payment/checkout`

- Auth required: Yes
- Request body:

```json
{
  "bookingId": 10
}
```

- Response `200 OK`

```json
"https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?...query..."
```

### GET `/payment/callback`

- Auth required: payment provider callback
- Request params:
  - dynamic VNPay callback params, usually including:
    - `vnp_TxnRef`
    - `vnp_ResponseCode`
    - `vnp_TransactionNo`
    - `vnp_SecureHash`
    - and other VNPay fields
- Request body: none
- Response `200 OK`
- Response body: empty

## Request and Response Models

### UserLoginRequest

```json
{
  "email": "string",
  "password": "string"
}
```

### UserRegisterRequest

```json
{
  "email": "string",
  "password": "string",
  "fullName": "string",
  "phone": "string",
  "gender": "string"
}
```

### UpdateProfileRequest

```json
{
  "fullName": "string",
  "phone": "string",
  "gender": "string"
}
```

### CreateRoomRequest

```json
{
  "roomNumber": "string",
  "pricePerNight": 0,
  "floor": 0,
  "description": "string",
  "roomType": "string",
  "url": ["string"]
}
```

### UpdateRoomRequest

```json
{
  "roomNumber": "string",
  "pricePerNight": 0,
  "floor": 0,
  "description": "string",
  "roomType": "string"
}
```

### SearchQuery

```json
{
  "roomNumber": "string",
  "pricePerNight": 0,
  "floor": 0,
  "roomType": "string"
}
```

### CreateBookingRequest

```json
{
  "roomId": 0,
  "checkInDate": "yyyy-MM-dd",
  "checkOutDate": "yyyy-MM-dd",
  "paymentMethod": "string"
}
```

### ModifyBookingRequest

```json
{
  "roomId": 0,
  "checkInDate": "yyyy-MM-dd",
  "checkOutDate": "yyyy-MM-dd"
}
```

### CheckoutRequest

```json
{
  "bookingId": 0
}
```

### ClaimsResponse

```json
{
  "userId": "string",
  "email": "string",
  "roles": ["ROLE_USER"]
}
```

### UserResponse

```json
{
  "id": "string",
  "email": "string",
  "password": null,
  "phone": "string",
  "fullName": "string",
  "enabled": true,
  "role": "USER"
}
```

### RoomResponse

```json
{
  "id": 1,
  "roomNumber": "string",
  "pricePerNight": 0,
  "floor": 0,
  "description": "string",
  "roomType": "string",
  "roomStatus": "string",
  "createdAt": "2026-04-04T10:00:00",
  "updateAt": "2026-04-04T10:00:00",
  "url": ["string"]
}
```

### BookingResponse

```json
{
  "id": 10,
  "userId": "string",
  "roomResponse": {
    "id": 1,
    "roomNumber": "string",
    "pricePerNight": 0,
    "floor": 0,
    "description": "string",
    "roomType": "string",
    "roomStatus": "string",
    "createdAt": "2026-04-04T10:00:00",
    "updateAt": "2026-04-04T10:00:00",
    "url": ["string"]
  },
  "checkInDate": "yyyy-MM-dd",
  "checkOutDate": "yyyy-MM-dd",
  "totalPrice": 0,
  "status": "PENDING",
  "sagaStatus": "STARTED",
  "failureReason": null,
  "createdAt": "2026-04-04T10:00:00",
  "updatedAt": "2026-04-04T10:00:00"
}
```

## Current API Groups

- `/auth/**` routed to `auth-service`
- `/users/**` routed to `user-service`
- `/rooms/**` routed to `room-service`
- `/bookings/**` routed to `booking-service`
- `/payment/**` routed to `payment-service`

