package com.shopverse.inventory.saga;

import com.shopverse.inventory.OutOfStockException;
import com.shopverse.inventory.saga.Events.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class InventoryEventListener {

    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);

    private final SagaStockService saga;
    private final EventPublisher publisher;
    private final ObjectMapper objectMapper;

    public InventoryEventListener(SagaStockService saga, EventPublisher publisher, ObjectMapper objectMapper) {
        this.saga = saga;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    // Step 2 of the saga: an order was created, try to hold its stock.
    @KafkaListener(topics = Topics.ORDER_CREATED)
    void orderCreated(String json) {
        var order = objectMapper.readValue(json, OrderCreated.class);
        try {
            saga.reserve(order);                       // the DB transaction commits here...
            log.info("Stock reserved for order {}", order.orderId());
            publisher.send(Topics.STOCK_RESERVED, order.orderId(),
                    new StockReserved(order.orderId(), order.total(), order.currency()));   // ...THEN we tell the others
        } catch (OutOfStockException e) {
            log.info("Stock rejected for order {}: {}", order.orderId(), e.getMessage());
            publisher.send(Topics.STOCK_REJECTED, order.orderId(), new OrderProblem(order.orderId(), "out of stock"));
        }
        // If the app crashes after the commit but before send() finishes, Kafka gives us this event AGAIN
        // (we never confirmed it). reserve() sees the reservations already exist and we simply send the reply again.
    }

    // Compensation: payment failed, give the stock back.
    @KafkaListener(topics = Topics.PAYMENT_FAILED)
    void paymentFailed(String json) {
        var result = objectMapper.readValue(json, PaymentResult.class);
        int released = saga.release(result.orderId());
        log.info("Payment failed for order {}: released {} reservation(s)", result.orderId(), released);
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED)
    void paymentCompleted(String json) {
        var result = objectMapper.readValue(json, PaymentResult.class);
        int confirmed = saga.confirm(result.orderId());
        log.info("Payment completed for order {}: confirmed {} reservation(s)", result.orderId(), confirmed);
    }
}