package com.shopverse.inventory.saga;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorConfig {

    // When a listener throws: try 2 more times, 1 second apart. Still failing? Move the message to
    // "<topic>-dlt" (dead letter topic) and go on with the next one. Spring Boot plugs this bean in by itself.
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), new FixedBackOff(1000L, 2));
    }

    // The DLT must have as many partitions as the original: a message from partition 2 goes to partition 2.
    @Bean
    NewTopic orderCreatedDlt() {
        return TopicBuilder.name(Topics.ORDER_CREATED + "-dlt").partitions(3).replicas(1).build();
    }
}