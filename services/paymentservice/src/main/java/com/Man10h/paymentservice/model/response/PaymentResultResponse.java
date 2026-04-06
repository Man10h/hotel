package com.Man10h.paymentservice.model.response;

import java.time.LocalDateTime;

public record PaymentResultResponse(
    Long paymentId,
    String txnRef,
    Long bookingId,
    Double amount,
    String status,
    String transactionId,
    LocalDateTime paidAt
) {
}
