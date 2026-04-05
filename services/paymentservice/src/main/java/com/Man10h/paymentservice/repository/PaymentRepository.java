package com.Man10h.paymentservice.repository;

import com.Man10h.paymentservice.model.entity.Payment;
import com.Man10h.paymentservice.model.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByBookingIdAndStatusIn(Long bookingId, List<PaymentStatus> status);
    Optional<Payment> findByTxnRef(String txnRef);
    Optional<Payment> findByBookingId(Long bookingId);
}
