package com.Man10h.bookingservice.model.event;

import java.time.LocalDate;

public record CreateBookingEvent (
    Long bookingId,
    Long roomId,
    String userId,
    LocalDate checkInDate,
    LocalDate checkOutDate,
    Double totalPrice,
    String eventId
) {
}
