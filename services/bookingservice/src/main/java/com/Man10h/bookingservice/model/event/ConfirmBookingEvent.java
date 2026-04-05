package com.Man10h.bookingservice.model.event;

public record ConfirmBookingEvent (
    String eventId,
    Long bookingId,
    Long paymentId
) {
}
