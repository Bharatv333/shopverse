package com.shopverse.inventory;

import com.shopverse.common.error.ConflictException;

public class OutOfStockException extends ConflictException {
    public OutOfStockException(Long productId, int wanted, int available){
        super("Product "+productId+": wanted "+wanted+", only "+available+" available");
    }
}
