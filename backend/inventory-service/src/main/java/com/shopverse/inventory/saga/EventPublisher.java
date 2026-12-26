package com.shopverse.inventory.saga;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.TimeUnit;

@Component
public class EventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper objectMapper;

    public EventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper objectMapper) {
        this.kafka = kafka;
        this.objectMapper = objectMapper;
    }

    // key = order id: all events of one order land in the same partition, so they stay in order
    public void send(String topic, Long orderId, Object event) {
        try {
            kafka.send(topic, String.valueOf(orderId), objectMapper.writeValueAsString(event)).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            // Throwing makes the listener fail, so Kafka delivers the incoming event again later.
            throw new IllegalStateException("Could not publish to " + topic, e);
        }
    }
}