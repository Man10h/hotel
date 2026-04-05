package com.Man10h.authservice.model.response;

public record ServiceTokenResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    String scope
) {
}
