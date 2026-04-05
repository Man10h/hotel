package com.Man10h.paymentservice.kafka.producer;

import com.Man10h.paymentservice.exception.GlobalException;
import com.Man10h.paymentservice.model.event.PaymentFailedEvent;
import com.Man10h.paymentservice.model.event.PaymentSuccessEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentProducerEvent {
    private final ObjectMapper objectMapper;
    private KafkaTemplate<String, String> kafkaTemplate;


    @Value("${kafka.topics.payment-success}")
    private String topicPaymentSuccess;

    @Value("${kafka.topics.payment-failed}")
    private String topicPaymentFailed;

    public void publishPaymentSuccessEvent(PaymentSuccessEvent event) {
        send(topicPaymentSuccess, String.valueOf(event.bookingId()), event);
    }

    public void publishPaymentFailedEvent(PaymentFailedEvent event) {
        send(topicPaymentFailed, String.valueOf(event.bookingId()), event);
    }

    private void send(String topic, String key, Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, key, json);
        } catch (JsonProcessingException e) {
            throw new GlobalException(e.getMessage());
        }
    }
}
