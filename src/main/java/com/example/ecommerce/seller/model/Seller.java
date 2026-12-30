package com.example.ecommerce.seller.model;

import java.time.Instant;
import java.util.UUID;

/** Seller account and its onboarding state. */
public record Seller(
        UUID id,
        UUID userId,
        String businessName,
        String taxCode,
        Status status,
        Instant approvedAt) {

    public enum Status {
        PENDING,
        APPROVED,
        REJECTED,
        SUSPENDED
    }
}
