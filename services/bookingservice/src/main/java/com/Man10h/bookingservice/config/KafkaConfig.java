package com.Man10h.bookingservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

@Configuration
public class KafkaConfig {

    @Value("${kafka.topics.booking-created}")   private String bookingCreated;
    @Value("${kafka.topics.booking-confirmed}")  private String bookingConfirmed;
    @Value("${kafka.topics.booking-cancelled}")  private String bookingCancelled;
    @Value("${kafka.topics.booking-modify-started}") private String bookingModifyStarted;
    @Value("${kafka.topics.room-reserved}")      private String roomReserved;
    @Value("${kafka.topics.room-reserve-failed}") private String roomReserveFailed;
    @Value("${kafka.topics.room-released}") private String roomReleased;
    @Value("${kafka.topics.room-release-failed}") private String roomReleaseFailed;
    @Value("${kafka.topics.payment-success}")    private String paymentSuccess;
    @Value("${kafka.topics.payment-failed}")     private String paymentFailed;


    @Bean
    public NewTopic topicBookingCreated() {
        return TopicBuilder.name(bookingCreated).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicBookingConfirmed() {
        return TopicBuilder.name(bookingConfirmed).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicBookingCancelled() {
        return TopicBuilder.name(bookingCancelled).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicBookingModifyStarted() {
        return TopicBuilder.name(bookingModifyStarted).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicRoomReserved() {
        return TopicBuilder.name(roomReserved).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicRoomReserveFailed() {
        return TopicBuilder.name(roomReserveFailed).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicRoomReleased() {
        return TopicBuilder.name(roomReleased).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicRoomReleaseFailed() {
        return TopicBuilder.name(roomReleaseFailed).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicPaymentSuccess() {
        return TopicBuilder.name(paymentSuccess).partitions(3).replicas(1).build();
    }
    @Bean public NewTopic topicPaymentFailed() {
        return TopicBuilder.name(paymentFailed).partitions(3).replicas(1).build();
    }



    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String>
    kafkaListenerContainerFactory(ConsumerFactory<String, String> consumerFactory) {

        var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        factory.setConsumerFactory(consumerFactory);
        // Manual commit: ack only after successful processing
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }
}
