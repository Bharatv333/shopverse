package com.shopverse.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final BigDecimal maxAmount;

    public PaymentService(PaymentRepository payments, @Value("${shop.payment.max-amount:100000}") BigDecimal maxAmount) {
        this.payments = payments;
        this.maxAmount = maxAmount;
    }

    // Charge the customer ONCE per order. If we already did (duplicate event), return the earlier result.
    @Transactional
    public Payment charge(Long orderId, BigDecimal amount, String currency) {
        return payments.findFirstByOrderId(orderId).orElseGet(() -> {
            // FAKE rule so you can force a failure: big amounts are "declined by the bank"
            Payment.Status result = amount.compareTo(maxAmount) > 0 ? Payment.Status.FAILED : Payment.Status.SUCCEEDED;
            return payments.save(new Payment(orderId, amount, currency, result));
        });
    }
}