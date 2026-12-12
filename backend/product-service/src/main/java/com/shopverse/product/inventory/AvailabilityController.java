package com.shopverse.product.inventory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Products")
@RestController
public class AvailabilityController {

    public record Availability(Long productId, boolean inStock, int available) {}

    private final InventoryClient inventoryClient;

    public AvailabilityController(InventoryClient inventoryClient) {
        this.inventoryClient = inventoryClient;
    }

    @Operation(operationId = "getAvailability", summary = "Is this product in stock? (asks inventory-service)")
    @GetMapping("/api/products/{id}/availability")
    public Availability availability(@PathVariable Long id) {
        InventoryClient.Stock stock = inventoryClient.stockFor(id);
        return new Availability(id, stock.available() > 0, stock.available());
    }
}