package com.shopverse.order.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ShippingAddress(@NotBlank String name, @NotBlank String phone, @NotBlank String line1, String line2,
                              @NotBlank String city, @NotBlank String state, @NotBlank String postalCode,
                              @NotBlank @Size(min = 2, max = 2) String country) {
}
