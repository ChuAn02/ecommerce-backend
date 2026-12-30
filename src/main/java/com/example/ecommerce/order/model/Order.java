package com.example.ecommerce.order.model;

import java.math.BigDecimal;
import java.util.UUID;

/** Parent order created at checkout; item and address data are snapshotted. */
public record Order(
        UUID id,
        String orderCode,
        String checkoutIdempotencyKey,
        UUID customerId,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal shippingFee,
        BigDecimal totalAmount,
        String currency,
        Status status,
        PaymentStatus paymentStatus,
        String shippingAddressSnapshotJson) {

    public enum Status {
        PENDING_PAYMENT,
        PAID,
        PROCESSING,
        COMPLETED,
        CANCELLED
    }

    public enum PaymentStatus {
        PENDING,
        PAID,
        FAILED,
        REFUNDED
    }
}
