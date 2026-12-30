package com.example.ecommerce.notification.repository;

import com.example.ecommerce.notification.model.Notification;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for user notifications. */
public interface NotificationRepository {

    Optional<Notification> findById(UUID id);

    Notification save(Notification notification);
}
