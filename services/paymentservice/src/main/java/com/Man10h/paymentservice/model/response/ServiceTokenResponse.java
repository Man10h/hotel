package com.Man10h.paymentservice.model.response;

public record ServiceTokenResponse(
    String accessToken,
    String tokenType,
    long expiresIn,
    String scope
) {
}
