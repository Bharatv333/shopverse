package com.shopverse.order.order;

import java.math.BigDecimal;
import java.util.List;

public record OrderView(Long id, String orderNumber, OrderStatus status, BigDecimal total, String currency,
                        List<Line> items, List<String> history) {

    public record Line(Long productId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}
}