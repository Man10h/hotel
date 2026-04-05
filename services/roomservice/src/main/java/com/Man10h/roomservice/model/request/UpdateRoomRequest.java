package com.Man10h.roomservice.model.request;

public record UpdateRoomRequest(
    String roomNumber,
    Double pricePerNight,
    Integer floor,
    String description,
    String roomType
) {
}
