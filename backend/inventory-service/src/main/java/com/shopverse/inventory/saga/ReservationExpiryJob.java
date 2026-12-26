package com.shopverse.inventory.saga;

import com.shopverse.inventory.saga.Events.OrderProblem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Nobody paid in time (payment-service down, customer gone...)? Don't hold the stock forever.
@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

    private final SagaStockService saga;
    private final EventPublisher publisher;

    public ReservationExpiryJob(SagaStockService saga, EventPublisher publisher) {
        this.saga = saga;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${shop.reservation.check-every:10s}")
    public void releaseExpired() {
        for (Long orderId : saga.expiredOrders()) {
            int released = saga.release(orderId);
            if (released > 0) {
                log.info("Reservation for order {} expired: released {} item line(s)", orderId, released);
                publisher.send(Topics.RESERVATION_EXPIRED, orderId, new OrderProblem(orderId, "reservation expired"));
            }
        }
    }
}