package com.Man10h.paymentservice.model.event;

public record PaymentFailedEvent(
    String eventId,
    Long paymentId,
    Long bookingId
) {
}
