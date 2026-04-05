package com.Man10h.roomservice.model.event;


public record CancelBookingEvent(
    Long bookingId,
    Long roomId,
    String userId,
    String eventId
) {
}
