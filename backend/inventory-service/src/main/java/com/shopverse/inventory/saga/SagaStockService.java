package com.shopverse.inventory.saga;

import com.shopverse.inventory.OutOfStockException;
import com.shopverse.inventory.StockRepository;
import com.shopverse.inventory.saga.Events.OrderCreated;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

// inventory-service's part of the saga. Every method is ONE local transaction, and every method is
// idempotent: running it twice for the same order has the same effect as running it once.
@Service
public class SagaStockService {

    private final StockRepository stock;
    private final ReservationRepository reservations;
    private final Duration ttl;

    public SagaStockService(StockRepository stock, ReservationRepository reservations,
                            @Value("${shop.reservation.ttl:2m}") Duration ttl) {
        this.stock = stock;
        this.reservations = reservations;
        this.ttl = ttl;
    }

    // Hold stock for every item, or for none (the transaction rolls back if one item is short).
    // Returns true if the stock is held. Throws OutOfStockException if not.
    @Transactional
    public boolean reserve(OrderCreated order) {
        if (!reservations.findByOrderId(order.orderId()).isEmpty()) {
            return true;      // already done earlier: this is a DUPLICATE event. Don't reserve twice.
        }
        Instant expiresAt = Instant.now().plus(ttl);
        for (OrderCreated.Item item : order.items()) {
            if (stock.reserveAtomically(item.productId(), item.quantity()) == 0) {
                int available = stock.findById(item.productId()).map(s -> s.getAvailable()).orElse(0);
                throw new OutOfStockException(item.productId(), item.quantity(), available);   // rolls back the items before it too
            }
            reservations.save(new Reservation(order.orderId(), item.productId(), item.quantity(), expiresAt));
        }
        return true;
    }

    // COMPENSATION: undo the reservation. Only RESERVED rows are released, so a second call does nothing.
    @Transactional
    public int release(Long orderId) {
        List<Reservation> held = reservations.findByOrderIdAndStatus(orderId, Reservation.Status.RESERVED);
        for (Reservation r : held) {
            stock.release(r.getProductId(), r.getQuantity());
            r.setStatus(Reservation.Status.RELEASED);
        }
        return held.size();
    }

    // Paid: the held items are sold.
    @Transactional
    public int confirm(Long orderId) {
        List<Reservation> held = reservations.findByOrderIdAndStatus(orderId, Reservation.Status.RESERVED);
        for (Reservation r : held) {
            stock.confirm(r.getProductId(), r.getQuantity());
            r.setStatus(Reservation.Status.CONFIRMED);
        }
        return held.size();
    }

    @Transactional(readOnly = true)
    public List<Long> expiredOrders() {
        return reservations.findExpiredOrderIds(Instant.now());
    }
}