package com.shopverse.order.events;

import java.math.BigDecimal;
import java.util.List;

// The event order-service publishes. A FACT, in the past tense: "this order was created".
public record OrderCreated(Long orderId, Long userId, BigDecimal total, String currency, List<Item> items) {
    public record Item(Long productId, int quantity) {}
}
