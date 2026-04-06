package com.Man10h.paymentservice.service;

import com.Man10h.paymentservice.model.response.PaymentResultResponse;
import com.Man10h.paymentservice.model.response.VnPayIpnResponse;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public interface PaymentService {
    String checkout(String userId, Long bookingId, HttpServletRequest request);
    VnPayIpnResponse handleIpn(Map<String, String> params);
    PaymentResultResponse getPaymentResult(String txnRef);

}
