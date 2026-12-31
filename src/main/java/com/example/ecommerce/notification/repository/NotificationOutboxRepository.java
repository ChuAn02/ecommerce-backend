package com.example.ecommerce.notification.repository;

import com.example.ecommerce.notification.model.NotificationOutbox;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox, UUID> {
}
