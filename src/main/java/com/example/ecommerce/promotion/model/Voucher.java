package com.example.ecommerce.promotion.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Marketplace voucher with a time window and capped discount rules. */
public record Voucher(
        UUID id,
        String code,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal maxDiscount,
        BigDecimal minOrderValue,
        Instant startsAt,
        Instant endsAt,
        Integer usageLimit,
        Status status) {

    public enum DiscountType {
        FIXED_AMOUNT,
        PERCENTAGE
    }

    public enum Status {
        ACTIVE,
        INACTIVE,
        EXPIRED
    }
}
