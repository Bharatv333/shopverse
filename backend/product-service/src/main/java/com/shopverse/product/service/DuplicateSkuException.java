package com.shopverse.product.service;

import com.shopverse.common.error.ConflictException;

public class DuplicateSkuException extends ConflictException {
    public DuplicateSkuException(String sku){
        super("SKU "+sku+" already exists");
    }
}
