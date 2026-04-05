package com.Man10h.bookingservice.saga;

import com.Man10h.bookingservice.model.entity.OutboxEvent;
import com.Man10h.bookingservice.model.entity.OutboxStatus;
import com.Man10h.bookingservice.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelay {
    @Value("${outbox.relay.batch-size}")
    private int batchSize;


    @Value("${outbox.relay.max-retry}")
    private int maxRetry;


    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${outbox.relay.fixed-delay-ms:1000}")
    @Transactional
    public void relay() {
        List<OutboxEvent> outboxRepositoryList =
            outboxRepository.findByStatus(OutboxStatus.PENDING, PageRequest.of(0, batchSize));

        if(outboxRepositoryList.isEmpty()){
            return;
        }
        for(OutboxEvent event : outboxRepositoryList) {
            try{
                kafkaTemplate.send(
                    toTopic(event.getEventType()),
                    String.valueOf(event.getBookingId()),
                    event.getPayload()
                ).get();
                log.info("Send message successfully");
                event.markSent();
                outboxRepository.save(event);
            } catch (Exception e) {
                event.incrementRetry(maxRetry);

                if (event.getStatus() == OutboxStatus.FAILED) {
                   //event publish failed after retry
                }
            }
        }
    }

    public void processedEvent(OutboxEvent outboxEvent) {
        outboxEvent.markSent();
        outboxRepository.save(outboxEvent);
    }

    private String toTopic(String eventType) {
        return eventType.toLowerCase().replace("_", ".");
    }
}
