package com.shopverse.order.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

// "Write this event down. It will be sent to Kafka soon."
@Component
public class Outbox {
    private final OutboxRepository repository;
    private final ObjectMapper objectMapper;

    public Outbox(OutboxRepository repository, ObjectMapper objectMapper){
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    // MANDATORY: must be called inside an existing transaction (the one that saves the order).
    // That's the whole point: order and event are saved together, or not at all.
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(String topic, Object key, Object event){
        repository.save(new OutboxEvent(topic, String.valueOf(key), objectMapper.writeValueAsString(event)));
    }
}
