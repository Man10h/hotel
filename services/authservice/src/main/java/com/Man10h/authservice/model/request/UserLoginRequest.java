package com.Man10h.authservice.model.request;

public record UserLoginRequest(
    String email,
    String password
) {
}
