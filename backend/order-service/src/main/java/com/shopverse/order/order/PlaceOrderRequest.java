package com.shopverse.order.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

// userId comes from the request for now. After the JWT lessons it comes from the token.
public record PlaceOrderRequest(@NotNull Long userId,
                                @NotEmpty List<@Valid Line> items,
                                @NotNull @Valid ShippingAddress shipping) {

    public record Line(@NotNull Long productId, @Min(1) @Max(100) int quantity) {}
}