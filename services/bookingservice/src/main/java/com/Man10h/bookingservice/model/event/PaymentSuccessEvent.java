package com.Man10h.bookingservice.model.event;

public record PaymentSuccessEvent(
    String eventId,
    Long paymentId,
    Long bookingId
) {
}
