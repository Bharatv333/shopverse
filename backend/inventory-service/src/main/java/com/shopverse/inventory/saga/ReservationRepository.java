package com.shopverse.inventory.saga;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    List<Reservation> findByOrderId(Long orderId);

    List<Reservation> findByOrderIdAndStatus(Long orderId, Reservation.Status status);

    // orders that still hold stock after their time ran out
    @Query("select distinct r.orderId from Reservation r where r.status = 'RESERVED' and r.expiresAt < :now")
    List<Long> findExpiredOrderIds(Instant now);
}