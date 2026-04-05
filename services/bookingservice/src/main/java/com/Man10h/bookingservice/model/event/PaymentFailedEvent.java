package com.Man10h.bookingservice.model.event;

public record PaymentFailedEvent(
    String eventId,
    Long paymentId,
    Long bookingId
) {
}
