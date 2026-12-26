package com.shopverse.inventory;

import com.shopverse.inventory.saga.ReservationRepository;
import com.shopverse.inventory.saga.Topics;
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
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class InventorySagaTest {

    // each test uses its own order ids, so tests don't see each other's events
    static final AtomicLong NEXT_ORDER = new AtomicLong(System.currentTimeMillis() % 1_000_000 * 100);

    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired StockRepository stock;
    @Autowired ReservationRepository reservations;
    @Autowired ConsumerFactory<String, String> consumerFactory;

    Consumer<String, String> replies;

    @BeforeEach
    void listenToReplies() {
        replies = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null);
        List<TopicPartition> partitions = new ArrayList<>();
        for (String topic : List.of(Topics.STOCK_RESERVED, Topics.STOCK_REJECTED)) {
            await().until(() -> !replies.partitionsFor(topic).isEmpty());      // topics are created on startup
            replies.partitionsFor(topic).forEach(p -> partitions.add(new TopicPartition(topic, p.partition())));
        }
        replies.assign(partitions);
        replies.seekToEnd(partitions);
        partitions.forEach(replies::position);   // fix "the end" NOW, before we send anything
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

    private String orderCreated(long orderId, long productId, int quantity) {
        return """
                {"orderId": %d, "userId": 7, "total": 1000.00, "currency": "INR",
                 "items": [{"productId": %d, "quantity": %d}]}""".formatted(orderId, productId, quantity);
    }

    private int available(long productId) {
        return stock.findById(productId).orElseThrow().getAvailable();
    }

    @Test
    void reservesStockAndAnswersStockReserved() {
        long orderId = NEXT_ORDER.incrementAndGet();
        int before = available(6L);

        kafka.send(Topics.ORDER_CREATED, String.valueOf(orderId), orderCreated(orderId, 6L, 2));

        assertThat(repliesFor(orderId, 1)).containsExactly(Topics.STOCK_RESERVED);
        assertThat(available(6L)).isEqualTo(before - 2);
        assertThat(reservations.findByOrderId(orderId)).hasSize(1);
    }

    @Test
    void theSameEventTwiceReservesOnlyOnce() {
        long orderId = NEXT_ORDER.incrementAndGet();
        int before = available(6L);
        String event = orderCreated(orderId, 6L, 3);

        kafka.send(Topics.ORDER_CREATED, String.valueOf(orderId), event);
        kafka.send(Topics.ORDER_CREATED, String.valueOf(orderId), event);      // at-least-once: a duplicate

        // two replies (we answer every time)... but stock went down only ONCE
        assertThat(repliesFor(orderId, 2)).containsExactly(Topics.STOCK_RESERVED, Topics.STOCK_RESERVED);
        assertThat(available(6L)).isEqualTo(before - 3);
        assertThat(reservations.findByOrderId(orderId)).hasSize(1);
    }

    @Test
    void outOfStockAnswersStockRejectedAndChangesNothing() {
        long orderId = NEXT_ORDER.incrementAndGet();

        kafka.send(Topics.ORDER_CREATED, String.valueOf(orderId), orderCreated(orderId, 4L, 1));   // product 4 has 0

        assertThat(repliesFor(orderId, 1)).containsExactly(Topics.STOCK_REJECTED);
        assertThat(reservations.findByOrderId(orderId)).isEmpty();
    }

    @Test
    void paymentFailedGivesTheStockBack() {
        long orderId = NEXT_ORDER.incrementAndGet();
        int before = available(5L);
        kafka.send(Topics.ORDER_CREATED, String.valueOf(orderId), orderCreated(orderId, 5L, 4));
        assertThat(repliesFor(orderId, 1)).containsExactly(Topics.STOCK_RESERVED);
        assertThat(available(5L)).isEqualTo(before - 4);

        kafka.send(Topics.PAYMENT_FAILED, String.valueOf(orderId), "{\"orderId\":" + orderId + ",\"reason\":\"card declined\"}");

        await().atMost(Duration.ofSeconds(15)).until(() -> available(5L) == before);
        assertThat(reservations.findByOrderId(orderId).get(0).getStatus().name()).isEqualTo("RELEASED");
    }
}