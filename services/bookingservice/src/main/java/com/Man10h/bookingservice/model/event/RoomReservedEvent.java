package com.Man10h.bookingservice.model.event;

public record RoomReservedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
