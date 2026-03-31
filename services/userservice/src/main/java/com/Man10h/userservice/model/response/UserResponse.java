package com.Man10h.userservice.model.response;

public record UserResponse(
    String id,
    String email,
    String password,
    String phone,
    String fullName,
    Boolean enabled,
    String role
) {
}
