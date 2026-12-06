package com.shopverse.inventory;

import com.shopverse.common.error.NotFoundException;

public class StockNotFoundException extends NotFoundException {
    public StockNotFoundException(Long productId){
        super("No stock record for product " + productId);
    }
}
