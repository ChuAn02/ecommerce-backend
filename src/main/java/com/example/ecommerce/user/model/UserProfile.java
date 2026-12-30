package com.example.ecommerce.user.model;

import java.time.LocalDate;
import java.util.UUID;

/** Profile data associated with an authentication account. */
public record UserProfile(
        UUID id,
        UUID authUserId,
        String fullName,
        String phone,
        String avatarUrl,
        LocalDate dateOfBirth) {
}
