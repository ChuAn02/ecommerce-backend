package com.example.ecommerce.auth.model;

import java.util.UUID;

public record AuthUser(UUID id, String email, String passwordHash, String status, boolean emailVerified) {
}
