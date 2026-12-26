package com.shopverse.inventory.saga;

// inventory-service's own copy of the topic names it reads and writes.
public final class Topics {
    public static final String ORDER_CREATED = "order-created";
    public static final String STOCK_RESERVED = "stock-reserved";
    public static final String STOCK_REJECTED = "stock-rejected";
    public static final String PAYMENT_COMPLETED = "payment-completed";
    public static final String PAYMENT_FAILED = "payment-failed";
    public static final String RESERVATION_EXPIRED = "reservation-expired";

    private Topics() {}
}