package com.shopverse.inventory.saga;

import java.math.BigDecimal;
import java.util.List;

// inventory-service's own copies of the events it reads and writes. Only the fields it needs.
public final class Events {

    // in: from order-service
    public record OrderCreated(Long orderId, Long userId, BigDecimal total, String currency, List<Item> items) {
        public record Item(Long productId, int quantity) {}
    }

    // out: "stock is held". total and currency are passed along, because payment-service needs them next.
    public record StockReserved(Long orderId, BigDecimal total, String currency) {}

    // out: "we couldn't hold the stock" / "nobody paid in time, stock released"
    public record OrderProblem(Long orderId, String reason) {}

    // in: from payment-service (both completed and failed)
    public record PaymentResult(Long orderId, String reason) {}

    private Events() {}
}