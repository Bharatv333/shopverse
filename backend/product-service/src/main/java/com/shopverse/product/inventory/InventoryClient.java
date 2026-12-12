package com.shopverse.product.inventory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// product-service's only way to learn about stock: ask inventory-service over HTTP.
// It never reads inventory_db (Lesson 11).
@Component
public class InventoryClient {

    // Our own small copy of inventory's answer, with only the fields we need (Lesson 11, question 2).
    public record Stock(Long productId, int available) {}

    private final RestClient inventoryRestClient;

    public InventoryClient(RestClient inventoryRestClient) {
        this.inventoryRestClient = inventoryRestClient;
    }

    public Stock stockFor(Long productId) {
        return inventoryRestClient.get()
                .uri("/api/stock/{productId}", productId)
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                    throw new StockUnknownException(productId);
                })
                .body(Stock.class);
        // No timeout, retry or fallback yet. If inventory is down this call fails. Lesson 14 fixes that.
    }
}