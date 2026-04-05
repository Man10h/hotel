package com.Man10h.paymentservice.model.event;

public record PaymentSuccessEvent(
    String eventId,
    Long paymentId,
    Long bookingId
) {
}
