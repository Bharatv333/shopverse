package com.shopverse.order;

import com.shopverse.order.client.ProductClient;
import com.shopverse.order.client.ProductClient.ProductInfo;
import com.shopverse.order.events.Topics;
import com.shopverse.order.order.OrderStatus;
import com.shopverse.order.order.OrderService;
import com.shopverse.order.outbox.OutboxRepository;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderSagaTest {

    static final String BODY = """
            {"userId": 7,
             "items": [{"productId": 2, "quantity": 3}],
             "shipping": {"name": "Asha", "phone": "9999999999", "line1": "1 MG Road",
                          "city": "Bengaluru", "state": "KA", "postalCode": "560001", "country": "IN"}}
            """;

    @Autowired MockMvc mvc;
    @Autowired OrderService orderService;
    @Autowired OutboxRepository outbox;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired ObjectMapper objectMapper;
    @Autowired ConsumerFactory<String, String> consumerFactory;

    @MockitoBean ProductClient productClient;     // product-service isn't running in tests

    @BeforeEach
    void prices() {
        when(productClient.find(2L)).thenReturn(new ProductInfo(2L, "EL-MOU-002", "Wireless Mouse", new BigDecimal("799.00"), "INR"));
    }

    private long placeOrder() throws Exception {
        String json = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.total").value(2397.00))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void placingAnOrderPublishesOrderCreatedThroughTheOutbox() throws Exception {
        long orderId = placeOrder();

        // the outbox publisher sends it within about half a second
        await().atMost(Duration.ofSeconds(10)).until(() -> outbox.findAll().stream().allMatch(e -> e.getSentAt() != null));

        // a consumer made by Spring's factory, so it talks to the TEST Kafka container
        // (spring.kafka.bootstrap-servers still says localhost:9092; @ServiceConnection works around the property)
        try (var consumer = consumerFactory.createConsumer("test-" + UUID.randomUUID(), null)) {
            // read the topic from the start, all partitions, without joining a consumer group (faster in a test)
            var partitions = consumer.partitionsFor(Topics.ORDER_CREATED).stream()
                    .map(p -> new TopicPartition(p.topic(), p.partition())).toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            JsonNode found = null;
            long end = System.currentTimeMillis() + 20_000;
            while (found == null && System.currentTimeMillis() < end) {
                for (var record : consumer.poll(Duration.ofMillis(500))) {
                    JsonNode event = objectMapper.readTree(record.value());
                    if (event.get("orderId").asLong() == orderId) {
                        assertThat(record.key()).isEqualTo(String.valueOf(orderId));
                        found = event;
                    }
                }
            }
            assertThat(found).isNotNull();
            assertThat(found.get("total").decimalValue()).isEqualByComparingTo("2397.00");
            assertThat(found.get("items").get(0).get("quantity").asInt()).isEqualTo(3);
        }
    }

    @Test
    void paymentCompletedMakesTheOrderPaid() throws Exception {
        long orderId = placeOrder();
        kafka.send(Topics.PAYMENT_COMPLETED, String.valueOf(orderId), "{\"orderId\":" + orderId + "}");
        await().atMost(Duration.ofSeconds(15)).until(() -> orderService.view(orderId).status() == OrderStatus.PAID);
        assertThat(orderService.view(orderId).history()).containsExactly("PENDING", "PENDING -> PAID");
    }

    @Test
    void paymentFailedCancelsAndALateDuplicateChangesNothing() throws Exception {
        long orderId = placeOrder();
        kafka.send(Topics.PAYMENT_FAILED, String.valueOf(orderId), "{\"orderId\":" + orderId + ",\"reason\":\"card declined\"}");
        await().atMost(Duration.ofSeconds(15)).until(() -> orderService.view(orderId).status() == OrderStatus.CANCELLED);

        // the same event again (Kafka delivers at least once): still CANCELLED, no second history row
        kafka.send(Topics.PAYMENT_FAILED, String.valueOf(orderId), "{\"orderId\":" + orderId + ",\"reason\":\"card declined\"}");
        Thread.sleep(2000);
        assertThat(orderService.view(orderId).history()).containsExactly("PENDING", "PENDING -> CANCELLED");
    }

    @Test
    void sameIdempotencyKeyGivesTheSameOrder() throws Exception {
        String first = mvc.perform(post("/api/orders").header("Idempotency-Key", "click-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/orders").header("Idempotency-Key", "click-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(second).get("id").asLong()).isEqualTo(objectMapper.readTree(first).get("id").asLong());
    }
}