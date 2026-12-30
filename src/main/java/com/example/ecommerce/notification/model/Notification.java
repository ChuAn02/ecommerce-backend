package com.example.ecommerce.notification.model;

import java.time.Instant;
import java.util.UUID;

/** Persisted notification for a platform user. */
public record Notification(
        UUID id,
        UUID userId,
        String title,
        String content,
        String type,
        Status status,
        Instant createdAt,
        Instant readAt) {

    public enum Status {
        UNREAD,
        READ,
        FAILED
    }
}
