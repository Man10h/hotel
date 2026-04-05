package com.Man10h.paymentservice.kafka.consumer;

import com.Man10h.paymentservice.exception.GlobalException;
import com.Man10h.paymentservice.exception.PaymentNotFoundException;
import com.Man10h.paymentservice.model.entity.Payment;
import com.Man10h.paymentservice.model.event.ConfirmBookingEvent;

import com.Man10h.paymentservice.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentConsumerEvent {

    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${kafka.topics.booking-confirmed}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onBookingConfirm(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            ConfirmBookingEvent event = objectMapper.readValue(record.value(), ConfirmBookingEvent.class);
            Payment payment = paymentRepository.findById(event.paymentId())
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found"));
            payment.confirmPayment();
            paymentRepository.save(payment);

            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }
}
