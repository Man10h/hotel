package com.Man10h.paymentservice.service;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

public interface PaymentService {
    public String checkout(String userId, Long bookingId, HttpServletRequest request);
    public String callback(Map<String, String> params);

}
