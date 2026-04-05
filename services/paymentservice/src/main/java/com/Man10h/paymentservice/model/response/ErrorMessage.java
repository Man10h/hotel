package com.Man10h.paymentservice.model.response;

public record ErrorMessage (
    String message,
    String reason,
    int code
) {
}
