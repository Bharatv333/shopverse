package com.shopverse.product.inventory;

import com.shopverse.common.error.NotFoundException;

public class StockUnknownException extends NotFoundException {
    public StockUnknownException(Long productId) {
        super("Inventory has no stock record for product " + productId);
    }
}