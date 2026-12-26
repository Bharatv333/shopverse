package com.shopverse.order.order;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 202 Accepted, not 201 Created: the order exists, but its final result (PAID or CANCELLED) comes later.
    @PostMapping
    public ResponseEntity<OrderView> place(@Valid @RequestBody PlaceOrderRequest request,
                                           @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey){
        var placed = orderService.place(request, idempotencyKey);
        var view = orderService.view(placed.order().getId());
        return ResponseEntity.status(placed.created() ? HttpStatus.ACCEPTED : HttpStatus.OK)
                .location(URI.create("/api/orders/"+view.id()))
                .body(view);
    }

    @GetMapping("/{id}")
    public OrderView get(@PathVariable Long id) {
        return orderService.view(id);
    }
}
