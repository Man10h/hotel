package com.Man10h.bookingservice.model.event;

public record RoomReleaseFailedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
