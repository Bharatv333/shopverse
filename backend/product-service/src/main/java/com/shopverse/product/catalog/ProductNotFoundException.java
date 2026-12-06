package com.shopverse.product.catalog;

import com.shopverse.common.error.NotFoundException;

public class ProductNotFoundException extends NotFoundException {
    public ProductNotFoundException(Long id){
        super("Product "+id+" not found");
    }
}
