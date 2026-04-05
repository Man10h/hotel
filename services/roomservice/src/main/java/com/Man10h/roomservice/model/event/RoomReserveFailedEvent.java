package com.Man10h.roomservice.model.event;

public record RoomReserveFailedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
