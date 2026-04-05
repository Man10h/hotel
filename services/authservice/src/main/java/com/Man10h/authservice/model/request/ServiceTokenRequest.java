package com.Man10h.authservice.model.request;

public record ServiceTokenRequest(
    String clientId,
    String clientSecret,
    String scope
) {
}
