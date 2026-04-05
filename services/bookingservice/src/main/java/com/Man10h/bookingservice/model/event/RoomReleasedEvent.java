package com.Man10h.bookingservice.model.event;

public record RoomReleasedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
