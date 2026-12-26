package com.shopverse.order.order;

import com.shopverse.order.client.ProductClient;
import com.shopverse.order.events.OrderCreated;
import com.shopverse.order.events.Topics;
import com.shopverse.order.outbox.Outbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orders;
    private final OrderStatusChangeRepository history;
    private final ProductClient productClient;
    private final Outbox outbox;

    public OrderService(OrderRepository orders, OrderStatusChangeRepository history,
                        ProductClient productClient, Outbox outbox) {
        this.orders = orders;
        this.history = history;
        this.productClient = productClient;
        this.outbox = outbox;
    }

    public record Placed(Order order, boolean created) {}

    // Step 1 of the saga. ONE local transaction: save the order AND its OrderCreated event (outbox).
    // Then the HTTP request is done. Everything after this happens through events.
    @Transactional
    public Placed place(PlaceOrderRequest request, String idempotencyKey){
        String key = idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString();
        Optional<Order> existing = orders.findByUserIdAndIdempotencyKey(request.userId(), key);
        if(existing.isPresent()){
            return new Placed(existing.get(), false);    // same key again (double click): same order, no new one
        }

        Order order = new Order(newOrderNumber(), request.userId(), key, request.shipping());
        for(PlaceOrderRequest.Line line: request.items()){
            var product = productClient.find(line.productId());     // price from product-service (Lesson 14, with retry + breaker)
            order.addItem(product.id(), product.name(), product.sku(), product.price(), line.quantity(), product.currency());
        }
        orders.save(order);
        history.save(new OrderStatusChange(order.getId(), null, OrderStatus.PENDING));

        var event = new OrderCreated(order.getId(), order.getUserId(), order.getTotal(), order.getCurrency(),
                order.getItems().stream().map(i -> new OrderCreated.Item(i.getProductId(), i.getQuantity())).toList());
        outbox.add(Topics.ORDER_CREATED, order.getId(), event);

        log.info("Order {} placed: {} {}, status PENDING", order.getId(), order.getTotal(), order.getCurrency());
        return new Placed(order, true);
    }

    // Steps at the end of the saga. Only a PENDING order can move on.
    // If it already moved (the same event arrived twice, or a late event), we do nothing: that makes it IDEMPOTENT.
    @Transactional
    public void moveTo(Long orderId, OrderStatus newStatus, String reason){
        Order order = orders.findById(orderId).orElse(null);
        if(order == null){
            log.warn("Event for unknown order {}, ignored", orderId);
            return;
        }
        if(order.getStatus() != OrderStatus.PENDING){
            if(order.getStatus() == OrderStatus.CANCELLED && newStatus == OrderStatus.PAID){
                log.warn("Order {} was already CANCELLED but payment arrived: it must be refunded (Lesson 27)", orderId);
            }
            else{
                log.info("Order {} is already {}, ignoring {} ({})", orderId, order.getStatus(), newStatus, reason);
            }
            return;
        }
        OrderStatus old = order.getStatus();
        order.setStatus(newStatus);
        history.save(new OrderStatusChange(orderId, old, newStatus));
        log.info("Order {}: {} -> {} ({})", orderId, old, newStatus, reason);
    }

    @Transactional(readOnly = true)
    public OrderView view(Long id){
        Order o = orders.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
        var lines = o.getItems().stream()
                .map(i -> new OrderView.Line(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal()))
                .toList();
        var steps = history.findByOrderIdOrderByIdAsc(id).stream()
                .map(h -> (h.getFromStatus() == null ? "" : h.getFromStatus() + " -> ") + h.getToStatus())
                .toList();
        return new OrderView(o.getId(), o.getOrderNumber(), o.getStatus(), o.getTotal(), o.getCurrency(), lines, steps);
    }

    private String newOrderNumber() {
        // "SV-2026-" + 8 random characters. Good enough to be unique for us.
        return "SV-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
