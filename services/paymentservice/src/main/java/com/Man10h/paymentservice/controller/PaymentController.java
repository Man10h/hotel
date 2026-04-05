package com.Man10h.paymentservice.controller;

import com.Man10h.paymentservice.model.request.CheckoutRequest;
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

    @GetMapping("/callback")
    public ResponseEntity<?> callback(@AuthenticationPrincipal String userId,
                                      @RequestParam Map<String, String> params) {
        paymentService.callback(params);
        return ResponseEntity.ok().build();
    }
}
