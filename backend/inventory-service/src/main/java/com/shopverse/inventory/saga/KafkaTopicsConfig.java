package com.shopverse.inventory.saga;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

    // every topic inventory-service reads or writes (see order-service's KafkaTopicsConfig for why both)
    @Bean
    KafkaAdmin.NewTopics sagaTopics() {
        return new KafkaAdmin.NewTopics(
                topic(Topics.ORDER_CREATED),
                topic(Topics.STOCK_RESERVED),
                topic(Topics.STOCK_REJECTED),
                topic(Topics.PAYMENT_COMPLETED),
                topic(Topics.PAYMENT_FAILED),
                topic(Topics.RESERVATION_EXPIRED));
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}