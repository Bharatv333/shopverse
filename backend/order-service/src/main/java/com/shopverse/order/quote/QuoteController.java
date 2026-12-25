package com.shopverse.order.quote;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class QuoteController {
    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService){
        this.quoteService = quoteService;
    }

    // GET /api/orders/quote?productId=1&quantity=2
    // No @Validated on the class: Spring checks @Min/@Max on parameters by itself and common turns it into a 400.
    @GetMapping("/quote")
    public Quote quote(@RequestParam Long productId,
                       @RequestParam(defaultValue = "1") @Min(1) @Max(100) int quantity){
        return quoteService.quote(productId, quantity);
    }
}
