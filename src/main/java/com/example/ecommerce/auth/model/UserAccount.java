package com.example.ecommerce.auth.model;

import java.util.UUID;

/** Authentication account; the password field contains only a one-way hash. */
public record UserAccount(
        UUID id,
        String email,
        String passwordHash,
        Status status,
        boolean emailVerified) {

    public enum Status {
        ACTIVE,
        LOCKED
    }
}
