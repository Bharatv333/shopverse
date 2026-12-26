package com.shopverse.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

@Component
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    record StockReserved(Long orderId, BigDecimal total, String currency) {}
    record PaymentResult(Long orderId, BigDecimal amount, String reason) {}

    private final PaymentService paymentService;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper objectMapper;

    public PaymentEventListener(PaymentService paymentService, KafkaTemplate<String, String> kafka, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.kafka = kafka;
        this.objectMapper = objectMapper;
    }

    // Step 3 of the saga: stock is held, now take the money.
    @KafkaListener(topics = Topics.STOCK_RESERVED)
    void stockReserved(String json) throws Exception {
        var event = objectMapper.readValue(json, StockReserved.class);
        Payment payment = paymentService.charge(event.orderId(), event.total(), event.currency());

        boolean ok = payment.getStatus() == Payment.Status.SUCCEEDED;
        String topic = ok ? Topics.PAYMENT_COMPLETED : Topics.PAYMENT_FAILED;
        var result = new PaymentResult(event.orderId(), payment.getAmount(), ok ? null : "card declined: amount above limit");
        kafka.send(topic, String.valueOf(event.orderId()), objectMapper.writeValueAsString(result)).get(5, TimeUnit.SECONDS);
        log.info("Payment for order {} ({}): {}", event.orderId(), payment.getAmount(), payment.getStatus());
    }

    // every topic payment-service reads or writes, created on startup if missing
    @Bean
    static KafkaAdmin.NewTopics sagaTopics() {
        return new KafkaAdmin.NewTopics(
                TopicBuilder.name(Topics.STOCK_RESERVED).partitions(3).replicas(1).build(),
                TopicBuilder.name(Topics.PAYMENT_COMPLETED).partitions(3).replicas(1).build(),
                TopicBuilder.name(Topics.PAYMENT_FAILED).partitions(3).replicas(1).build());
    }
}