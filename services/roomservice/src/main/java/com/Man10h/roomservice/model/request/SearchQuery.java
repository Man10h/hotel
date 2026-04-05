package com.Man10h.roomservice.model.request;

public record SearchQuery (
    String roomNumber,
    Double pricePerNight,
    Integer floor,
    String roomType
) {
}
