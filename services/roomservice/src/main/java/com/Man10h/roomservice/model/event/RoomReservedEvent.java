package com.Man10h.roomservice.model.event;

public record RoomReservedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
