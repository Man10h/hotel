package com.Man10h.roomservice.model.event;

public record RoomReleaseFailedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
