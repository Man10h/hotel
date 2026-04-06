package com.Man10h.paymentservice.controller;

import com.Man10h.paymentservice.model.request.CheckoutRequest;
import com.Man10h.paymentservice.model.response.PaymentResultResponse;
import com.Man10h.paymentservice.model.response.VnPayIpnResponse;
import com.Man10h.paymentservice.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/payment")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/checkout")
    @PreAuthorize("hasAuthority('ROLE_USER')")
    public ResponseEntity<String> checkout(@AuthenticationPrincipal String userId,
                                           @RequestBody CheckoutRequest checkoutRequest,
                                           HttpServletRequest request) {
        return ResponseEntity.ok(paymentService.checkout(userId, checkoutRequest.bookingId(), request));
    }

    @GetMapping("/vnpay-ipn")
    public ResponseEntity<VnPayIpnResponse> vnpayIpn(@RequestParam Map<String, String> params) {
        return ResponseEntity.ok(paymentService.handleIpn(params));
    }

    // Keep legacy callback path to avoid breaking old VNPay config.
    @GetMapping("/callback")
    public ResponseEntity<VnPayIpnResponse> callback(@RequestParam Map<String, String> params) {
        return ResponseEntity.ok(paymentService.handleIpn(params));
    }

    @GetMapping("/txn/{txnRef}")
    public ResponseEntity<PaymentResultResponse> getPaymentResult(@PathVariable String txnRef) {
        return ResponseEntity.ok(paymentService.getPaymentResult(txnRef));
    }
}
