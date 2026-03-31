package com.Man10h.userservice.model.request;

public record UserLoginRequest(
    String email,
    String password
) {
}
