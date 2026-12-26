package com.shopverse.inventory.saga;

import jakarta.persistence.*;

import java.time.Instant;

// "These items are held for that order until expiresAt." One row per order and product.
@Entity
@Table(name = "stock_reservations")
public class Reservation {

    public enum Status { RESERVED, CONFIRMED, RELEASED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private Long productId;
    private int quantity;

    @Enumerated(EnumType.STRING)
    private Status status = Status.RESERVED;

    private Instant expiresAt;

    protected Reservation() {}

    public Reservation(Long orderId, Long productId, int quantity, Instant expiresAt) {
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.expiresAt = expiresAt;
    }

    public Long getOrderId() { return orderId; }
    public Long getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}