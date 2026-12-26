package com.shopverse.order.order;

import jakarta.persistence.*;

import java.time.Instant;

// One row per status change: PENDING -> PAID, PENDING -> CANCELLED ... A small audit trail.
@Entity
@Table(name = "order_status_history")
public class OrderStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;

    @Enumerated(EnumType.STRING)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    private OrderStatus toStatus;

    @Column(insertable = false, updatable = false)
    private Instant changedAt;

    protected OrderStatusChange() {}

    OrderStatusChange(Long orderId, OrderStatus from, OrderStatus to) {
        this.orderId = orderId;
        this.fromStatus = from;
        this.toStatus = to;
    }

    public OrderStatus getFromStatus() { return fromStatus; }
    public OrderStatus getToStatus() { return toStatus; }
}
