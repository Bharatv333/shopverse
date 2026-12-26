package com.shopverse.order.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration
public class KafkaTopicsConfig {

    // "Create these topics on startup if they don't exist yet": the one we WRITE and the ones we READ.
    // Declaring the ones we read matters: a listener that starts before its topic exists may get only
    // SOME of its partitions, and events on the others wait up to 5 minutes (see the lesson, Step 9).
    @Bean
    KafkaAdmin.NewTopics sagaTopics() {
        return new KafkaAdmin.NewTopics(
                topic(Topics.ORDER_CREATED),
                topic(Topics.PAYMENT_COMPLETED),
                topic(Topics.PAYMENT_FAILED),
                topic(Topics.STOCK_REJECTED),
                topic(Topics.RESERVATION_EXPIRED));
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
