package com.shopverse.order.events;

// Every topic in the order saga, in one place. (Each service keeps its OWN copy of these names: no shared code, Lesson 11.)
public final class Topics {
    public static final String ORDER_CREATED = "order-created";
    public static final String STOCK_RESERVED = "stock-reserved";
    public static final String STOCK_REJECTED = "stock-rejected";
    public static final String PAYMENT_COMPLETED = "payment-completed";
    public static final String PAYMENT_FAILED = "payment-failed";
    public static final String RESERVATION_EXPIRED = "reservation-expired";

    private Topics() {}
}
