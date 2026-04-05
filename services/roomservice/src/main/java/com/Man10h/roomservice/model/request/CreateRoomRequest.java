package com.Man10h.roomservice.model.request;

import java.util.List;

public record CreateRoomRequest(
    String roomNumber,
    Double pricePerNight,
    Integer floor,
    String description,
    String roomType,
    List<String> url
) {
}
