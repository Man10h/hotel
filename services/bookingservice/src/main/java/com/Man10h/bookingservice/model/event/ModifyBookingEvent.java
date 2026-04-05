package com.Man10h.bookingservice.model.event;

import java.time.LocalDate;

public record ModifyBookingEvent(
    Long bookingId,
    Long oldRoomId,
    Long newRoomId,
    String userId,
    LocalDate checkInDate,
    LocalDate checkOutDate,
    Double totalPrice,
    String eventId
) {
}
