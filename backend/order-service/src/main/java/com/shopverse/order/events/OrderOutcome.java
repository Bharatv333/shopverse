package com.shopverse.order.events;

// What order-service needs from the replies of inventory and payment: which order, and why (for the log).
// Jackson ignores the other fields in their JSON.
public record OrderOutcome(Long orderId, String reason) {
}
