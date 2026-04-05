package com.Man10h.bookingservice.model.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record BookingResponse (
    Long id,
    String userId,
    RoomResponse roomResponse,
    LocalDate checkInDate,
    LocalDate checkOutDate,
    Double totalPrice,
    String status,
    String sagaStatus,
    String failureReason,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
){
}
