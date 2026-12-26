package com.shopverse.order.order;

import com.shopverse.common.error.NotFoundException;

public class OrderNotFoundException extends NotFoundException {
    public OrderNotFoundException(Long id) {
        super("Order " + id + " not found");
    }
}