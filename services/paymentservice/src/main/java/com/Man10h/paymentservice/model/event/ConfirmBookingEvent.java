package com.Man10h.paymentservice.model.event;

public record ConfirmBookingEvent (
    String eventId,
    Long bookingId,
    Long paymentId
) {
}
