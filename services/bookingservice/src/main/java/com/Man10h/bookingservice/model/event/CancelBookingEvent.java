package com.Man10h.bookingservice.model.event;


public record CancelBookingEvent(
    Long bookingId,
    Long roomId,
    String userId,
    String eventId
) {
}
