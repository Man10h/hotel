package com.Man10h.roomservice.kafka.producer;

import com.Man10h.roomservice.exceptions.GlobalException;
import com.Man10h.roomservice.model.event.RoomReleaseFailedEvent;
import com.Man10h.roomservice.model.event.RoomReleasedEvent;
import com.Man10h.roomservice.model.event.RoomReserveFailedEvent;
import com.Man10h.roomservice.model.event.RoomReservedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoomEventProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.room-reserved}")
    private String topicRoomReserved;

    @Value("${kafka.topics.room-reserve-failed}")
    private String topicRoomReserveFailed;

    @Value("${kafka.topics.room-released}")
    private String topicRoomReleased;

    @Value("${kafka.topics.room-release-failed}")
    private String topicRoomReleaseFailed;

    public void publishRoomReserved(RoomReservedEvent event) {
        send(topicRoomReserved, String.valueOf(event.bookingId()), event);
    }

    public void publishRoomReserveFailed(RoomReserveFailedEvent event) {
        send(topicRoomReserveFailed, String.valueOf(event.bookingId()), event);
    }

    public void publishRoomReleased(RoomReleasedEvent event) {
        send(topicRoomReleased, String.valueOf(event.bookingId()), event);
    }

    public void publishRoomReleaseFailed(RoomReleaseFailedEvent event) {
        send(topicRoomReleaseFailed, String.valueOf(event.bookingId()), event);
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
