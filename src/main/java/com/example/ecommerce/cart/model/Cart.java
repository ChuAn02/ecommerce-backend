package com.example.ecommerce.cart.model;

import java.util.UUID;

/** Customer cart. Prices are intentionally resolved again during checkout. */
public record Cart(UUID id, UUID userId, Status status) {

    public enum Status {
        ACTIVE,
        CHECKED_OUT,
        ABANDONED
    }
}
