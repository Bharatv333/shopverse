package com.shopverse.order.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

// Every half second: send unsent outbox rows to Kafka, then mark them sent.
@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxRepository repository, KafkaTemplate<String, String> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelay = 500)
    @Transactional
    public void publish(){
        for(OutboxEvent event: repository.findTop100BySentAtIsNullOrderByIdAsc()){
            try{
                // .get(): wait until Kafka confirms it stored the message. Only then mark it sent.
                kafka.send(event.getTopic(), event.getKey(), event.getPayload()).get(5, TimeUnit.SECONDS);
                event.markSent();
                log.info("Published outbox event {} to '{}' (key {})", event.getId(), event.getTopic(), event.getKey());
            } catch (Exception e) {
                // Kafka is down? Stop here and try again in half a second. Nothing is lost: the row is still unsent.
                log.warn("Kafka not reachable, will retry outbox event {}: {}", event.getId(), e.toString());
                return;
            }
        }
    }
}
