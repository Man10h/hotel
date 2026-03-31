package com.Man10h.userservice.model.request;

public record UpdateProfileRequest (
    String fullName,
    String phone,
    String gender
) {
}
