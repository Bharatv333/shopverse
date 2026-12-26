package com.shopverse.order.order;

import com.shopverse.order.events.OrderOutcome;
import com.shopverse.order.events.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

// The end of the saga: replies from inventory and payment decide the order's final status.
@Component
public class OrderEventListener {
    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    public OrderEventListener(OrderService orderService, ObjectMapper objectMapper) {
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED)
    void paymentCompleted(String json){
        var e = objectMapper.readValue(json, OrderOutcome.class);
        orderService.moveTo(e.orderId(), OrderStatus.PAID, "payment completed");
    }

    @KafkaListener(topics = {Topics.PAYMENT_FAILED, Topics.STOCK_REJECTED, Topics.RESERVATION_EXPIRED})
    void orderFailed(String json) {
        var e = objectMapper.readValue(json, OrderOutcome.class);
        orderService.moveTo(e.orderId(), OrderStatus.CANCELLED, e.reason());
    }
}
