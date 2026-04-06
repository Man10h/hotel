package com.Man10h.paymentservice.service.impl;

import com.Man10h.paymentservice.exception.PaymentNotFoundException;
import com.Man10h.paymentservice.kafka.producer.PaymentProducerEvent;
import com.Man10h.paymentservice.model.entity.Payment;
import com.Man10h.paymentservice.model.entity.PaymentStatus;
import com.Man10h.paymentservice.model.event.PaymentFailedEvent;
import com.Man10h.paymentservice.model.event.PaymentSuccessEvent;
import com.Man10h.paymentservice.model.request.ServiceTokenRequest;
import com.Man10h.paymentservice.model.response.BookingResponse;
import com.Man10h.paymentservice.model.response.PaymentResultResponse;
import com.Man10h.paymentservice.model.response.ServiceTokenResponse;
import com.Man10h.paymentservice.model.response.VnPayIpnResponse;
import com.Man10h.paymentservice.repository.PaymentRepository;
import com.Man10h.paymentservice.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {
    @Value("${bookingservice.url}")
    private String bookingServiceUrl;
    @Value("${authservice.url}")
    private String authServiceUrl;
    @Value("${payment.service-auth.client-id}")
    private String serviceClientId;
    @Value("${payment.service-auth.client-secret}")
    private String serviceClientSecret;
    @Value("${payment.service-auth.scope}")
    private String serviceScope;

    private final PaymentRepository paymentRepository;
    private final RestTemplate restTemplate;
    private final VnPayService vnPayService;
    private final PaymentProducerEvent paymentProducerEvent;

    @Transactional
    public String checkout(String userId, Long bookingId, HttpServletRequest request) {
        String serviceAccessToken = getServiceAccessToken();

        String url = bookingServiceUrl + "/bookings/" + bookingId;
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(serviceAccessToken);

        HttpEntity<String> entity = new HttpEntity<>(headers);
        ResponseEntity<BookingResponse> response
            = restTemplate.exchange(url, HttpMethod.GET, entity, BookingResponse.class);
        if (response.getStatusCode().is2xxSuccessful()) {
            BookingResponse bookingResponse = response.getBody();

            if (bookingResponse == null) {
                throw new IllegalArgumentException("Response body is null");
            }

            if(!bookingResponse.userId().equals(userId)){
                throw new IllegalArgumentException("You can't access this booking");
            }

            if(!bookingResponse.sagaStatus().equals("ROOM_RESERVED")){
               throw new IllegalStateException("Room is not reserved");
            }

            if(paymentRepository.existsByBookingIdAndStatusIn(bookingId,
                List.of(PaymentStatus.SUCCESS))){
                throw new IllegalStateException("Payment already exists");
            }

            String txnRef = bookingId + String.valueOf(System.currentTimeMillis());

            Payment payment = Payment.builder()
                .bookingId(bookingId)
                .userId(userId)
                .amount(bookingResponse.totalPrice())
                .txnRef(txnRef)
                .status(PaymentStatus.PENDING)
                .build();
            paymentRepository.save(payment);
            return vnPayService.createPaymentUrl(payment, request);
        }

        return null;
    }

    @Override
    @Transactional
    public VnPayIpnResponse handleIpn(Map<String, String> params) {
        log.info("Handle ipn");
        if (!vnPayService.verifySignature(params)) {
            return new VnPayIpnResponse("97", "Invalid signature");
        }

        String txnRef = params.get("vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) {
            return new VnPayIpnResponse("01", "Order not found");
        }

        Payment payment = paymentRepository.findByTxnRef(txnRef).orElse(null);
        if (payment == null) {
            return new VnPayIpnResponse("01", "Order not found");
        }

        if (!isValidAmount(params.get("vnp_Amount"), payment.getAmount())) {
            return new VnPayIpnResponse("04", "Invalid amount");
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            return new VnPayIpnResponse("02", "Order already confirmed");
        }

        payment.setTransactionId(params.get("vnp_TransactionNo"));
        String responseCode = params.get("vnp_ResponseCode");

        if ("00".equals(responseCode)) {
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            paymentRepository.save(payment);

            PaymentSuccessEvent event = new PaymentSuccessEvent(
                UUID.randomUUID().toString(),
                payment.getId(),
                payment.getBookingId()
            );
            paymentProducerEvent.publishPaymentSuccessEvent(event);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);

            PaymentFailedEvent event = new PaymentFailedEvent(
                UUID.randomUUID().toString(),
                payment.getId(),
                payment.getBookingId()
            );
            paymentProducerEvent.publishPaymentFailedEvent(event);
        }

        return new VnPayIpnResponse("00", "Confirm Success");
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResultResponse getPaymentResult(String txnRef) {
        Payment payment = paymentRepository.findByTxnRef(txnRef)
            .orElseThrow(() -> new PaymentNotFoundException("Payment not found"));

        return new PaymentResultResponse(
            payment.getId(),
            payment.getTxnRef(),
            payment.getBookingId(),
            payment.getAmount(),
            payment.getStatus().name(),
            payment.getTransactionId(),
            payment.getPaidAt()
        );
    }

    private String getServiceAccessToken() {
        String url = authServiceUrl + "/auth/service-token";
        ServiceTokenRequest tokenRequest = new ServiceTokenRequest(
            serviceClientId,
            serviceClientSecret,
            serviceScope
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<ServiceTokenRequest> requestEntity = new HttpEntity<>(tokenRequest, headers);

        ResponseEntity<ServiceTokenResponse> tokenResponse = restTemplate.exchange(
            url,
            HttpMethod.POST,
            requestEntity,
            ServiceTokenResponse.class
        );

        if (!tokenResponse.getStatusCode().is2xxSuccessful() || tokenResponse.getBody() == null) {
            throw new IllegalStateException("Failed to get service token from auth service");
        }

        String accessToken = tokenResponse.getBody().accessToken();
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Service token is empty");
        }

        return accessToken;
    }

    private boolean isValidAmount(String rawVnpAmount, Double paymentAmount) {
        if (rawVnpAmount == null || rawVnpAmount.isBlank() || paymentAmount == null) {
            return false;
        }
        try {
            long vnpAmount = Long.parseLong(rawVnpAmount);
            long expectedAmount = BigDecimal.valueOf(paymentAmount)
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
            return vnpAmount == expectedAmount;
        } catch (NumberFormatException | ArithmeticException e) {
            return false;
        }
    }
}
