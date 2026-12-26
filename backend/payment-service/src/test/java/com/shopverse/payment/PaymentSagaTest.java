package com.shopverse.payment;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PaymentSagaTest {

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired PaymentRepository payments;
    @Autowired ConsumerFactory<String, String> consumerFactory;

    Consumer<String, String> replies;

    @BeforeEach
    void listenToReplies() {
        replies = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null);
        List<TopicPartition> partitions = new ArrayList<>();
        for (String topic : List.of(Topics.PAYMENT_COMPLETED, Topics.PAYMENT_FAILED)) {
            await().until(() -> !replies.partitionsFor(topic).isEmpty());
            replies.partitionsFor(topic).forEach(p -> partitions.add(new TopicPartition(topic, p.partition())));
        }
        replies.assign(partitions);
        replies.seekToEnd(partitions);
        partitions.forEach(replies::position);
    }

    @AfterEach
    void close() {
        replies.close();
    }

    private List<String> repliesFor(long orderId, int expected) {
        List<String> found = new ArrayList<>();
        long end = System.currentTimeMillis() + 20_000;
        while (found.size() < expected && System.currentTimeMillis() < end) {
            replies.poll(Duration.ofMillis(300)).forEach(r -> {
                if (r.key().equals(String.valueOf(orderId))) found.add(r.topic());
            });
        }
        return found;
    }

    private void stockReserved(long orderId, String total) {
        kafka.send(Topics.STOCK_RESERVED, String.valueOf(orderId),
                "{\"orderId\":" + orderId + ",\"total\":" + total + ",\"currency\":\"INR\"}");
    }

    @Test
    void smallAmountIsPaid() {
        stockReserved(101, "2397.00");
        assertThat(repliesFor(101, 1)).containsExactly(Topics.PAYMENT_COMPLETED);
        assertThat(payments.findFirstByOrderId(101L)).hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(Payment.Status.SUCCEEDED));
    }

    @Test
    void bigAmountIsDeclined() {
        stockReserved(102, "170000.00");
        assertThat(repliesFor(102, 1)).containsExactly(Topics.PAYMENT_FAILED);
    }

    @Test
    void theSameEventTwiceChargesOnlyOnce() {
        stockReserved(103, "799.00");
        stockReserved(103, "799.00");
        assertThat(repliesFor(103, 2)).containsExactly(Topics.PAYMENT_COMPLETED, Topics.PAYMENT_COMPLETED);
        assertThat(payments.findAll().stream().filter(p -> p.getOrderId() == 103L)).hasSize(1);
    }
}