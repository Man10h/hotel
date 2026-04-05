package com.Man10h.roomservice.model.event;

public record RoomReleasedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
