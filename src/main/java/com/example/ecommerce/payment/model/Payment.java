package com.example.ecommerce.payment.model;

import java.math.BigDecimal;
import java.util.UUID;

/** Payment attempt state for an order; never contains card or CVV data. */
public record Payment(
        UUID id,
        UUID orderId,
        UUID customerId,
        BigDecimal amount,
        String currency,
        String paymentMethod,
        Status status,
        String providerTransactionId) {

    public enum Status {
        PENDING,
        SUCCEEDED,
        FAILED,
        REFUNDED
    }
}
