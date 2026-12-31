package com.example.ecommerce.auth.dto;

import java.util.UUID;

public record AuthTokenResponse(UUID userId, String email, String accessToken, String refreshToken,
        String tokenType, long expiresIn) {
}
