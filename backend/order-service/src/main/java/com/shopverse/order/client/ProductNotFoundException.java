package com.shopverse.order.client;

import com.shopverse.common.error.NotFoundException;

public class ProductNotFoundException extends NotFoundException {

    protected ProductNotFoundException(Long id) {
        super("Product " + id + " not found");
    }
}
