package com.Man10h.roomservice.kafka.consumer;

import com.Man10h.roomservice.exceptions.AlreadyReservedException;
import com.Man10h.roomservice.exceptions.GlobalException;
import com.Man10h.roomservice.model.event.CancelBookingEvent;
import com.Man10h.roomservice.model.event.CreateBookingEvent;
import com.Man10h.roomservice.model.event.ModifyBookingEvent;
import com.Man10h.roomservice.service.RoomService;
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
public class RoomEventConsumer {

    private final ObjectMapper objectMapper;
    private final RoomService roomService;

    @KafkaListener(
        topics = "${kafka.topics.booking-created}",
        groupId = "room-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onBookingCreated(ConsumerRecord<String, String> record, Acknowledgment ack) {

        try {
            CreateBookingEvent event = objectMapper.readValue(record.value(), CreateBookingEvent.class);
            roomService.reserveRoom(event);
            ack.acknowledge();

        } catch (AlreadyReservedException e) {
            ack.acknowledge();
            log.info("booking.created: already processed, ACK | key={}", record.key());

        } catch (Exception e) {
            log.error("booking.created NACK | key={} error={}", record.key(), e.getMessage(), e);
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.booking-cancelled}",
        groupId = "room-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onBookingCancelled(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try{
            CancelBookingEvent event = objectMapper.readValue(record.value(), CancelBookingEvent.class);
            roomService.releaseRoom(event);
            ack.acknowledge();
        } catch (AlreadyReservedException e) {
            throw new AlreadyReservedException(e.getMessage()   );
        }
        catch (Exception e) {
            throw new GlobalException(e.getMessage());
        }
    }

    @KafkaListener(
        topics = "${kafka.topics.booking-modify-started}",
        groupId = "room-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void onBookingModifyStarted(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            ModifyBookingEvent event = objectMapper.readValue(record.value(), ModifyBookingEvent.class);
            roomService.reserveRoomForModify(event);
            ack.acknowledge();
        } catch (AlreadyReservedException e) {
            ack.acknowledge();
            log.info("booking.modify.started: already processed, ACK | key={}", record.key());
        } catch (Exception e) {
            log.error("booking.modify.started NACK | key={} error={}", record.key(), e.getMessage(), e);
        }
    }
}
