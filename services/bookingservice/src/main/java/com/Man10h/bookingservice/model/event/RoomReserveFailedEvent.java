package com.Man10h.bookingservice.model.event;

public record RoomReserveFailedEvent(
    String eventId,
    Long roomId,
    Long bookingId
) {
}
