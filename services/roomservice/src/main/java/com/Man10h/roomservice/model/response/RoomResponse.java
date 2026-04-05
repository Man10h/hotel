package com.Man10h.roomservice.model.response;

import org.springframework.cglib.core.Local;

import java.time.LocalDateTime;
import java.util.List;

public record RoomResponse(
    Long id,
    String roomNumber,
    Double pricePerNight,
    Integer floor,
    String description,
    String roomType,
    String roomStatus,
    LocalDateTime createdAt,
    LocalDateTime updateAt,
    List<String> url
) {
}
