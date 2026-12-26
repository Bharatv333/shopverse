package com.shopverse.payment;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "payments")
public class Payment {

    public enum Status { CREATED, SUCCEEDED, FAILED, REFUNDED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private String provider = "FAKE";    // a real provider (Stripe) comes in Lesson 27
    private BigDecimal amount;
    private String currency;

    @Enumerated(EnumType.STRING)
    private Status status = Status.CREATED;

    protected Payment() {}

    public Payment(Long orderId, BigDecimal amount, String currency, Status status) {
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
    }

    public Long getOrderId() { return orderId; }
    public BigDecimal getAmount() { return amount; }
    public Status getStatus() { return status; }
}