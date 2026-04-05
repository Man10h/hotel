package com.Man10h.paymentservice.model.request;

public record ServiceTokenRequest(
    String clientId,
    String clientSecret,
    String scope
) {
}
