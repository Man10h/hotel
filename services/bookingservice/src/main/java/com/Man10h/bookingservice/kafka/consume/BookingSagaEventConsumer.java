package com.Man10h.bookingservice.kafka.consume;

import com.Man10h.bookingservice.exception.GlobalException;
import com.Man10h.bookingservice.model.event.PaymentFailedEvent;
import com.Man10h.bookingservice.model.event.PaymentSuccessEvent;
import com.Man10h.bookingservice.model.event.RoomReleaseFailedEvent;
import com.Man10h.bookingservice.model.event.RoomReleasedEvent;
import com.Man10h.bookingservice.model.event.RoomReserveFailedEvent;
import com.Man10h.bookingservice.model.event.RoomReservedEvent;
import com.Man10h.bookingservice.saga.SagaOrchestrator;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingSagaEventConsumer {

    private final SagaOrchestrator sagaOrchestrator;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${kafka.topics.room-reserved}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onRoomReserved(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try{
            RoomReservedEvent event = objectMapper.readValue(record.value(), RoomReservedEvent.class);
            sagaOrchestrator.onRoomReserve(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.room-reserve-failed}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onRoomReserveFailed(ConsumerRecord<String, String> record, Acknowledgment ack) {

        try {
            RoomReserveFailedEvent event = objectMapper.readValue(record.value(), RoomReserveFailedEvent.class);
            sagaOrchestrator.onRoomReservedFailed(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }



    @KafkaListener(
        topics = "${kafka.topics.payment-success}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentSuccess(ConsumerRecord<String, String> record, Acknowledgment ack) {
        log.info("Received payment.success | key={} offset={}", record.key(), record.offset());
        try {
            PaymentSuccessEvent event = objectMapper.readValue(record.value(), PaymentSuccessEvent.class);
            sagaOrchestrator.onPaymentSuccess(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.payment-failed}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentFailed(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            PaymentFailedEvent event = objectMapper.readValue(record.value(), PaymentFailedEvent.class);
            sagaOrchestrator.onPaymentFailed(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.room-released}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onRoomReleased(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            RoomReleasedEvent event = objectMapper.readValue(record.value(), RoomReleasedEvent.class);
            sagaOrchestrator.onRoomReleased(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.room-release-failed}",
        groupId = "booking-saga-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onRoomReleaseFailed(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            RoomReleaseFailedEvent event = objectMapper.readValue(record.value(), RoomReleaseFailedEvent.class);
            sagaOrchestrator.onRoomReleaseFailed(event);
            ack.acknowledge();
        } catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }
}
