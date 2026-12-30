package com.example.ecommerce.order.repository;

import com.example.ecommerce.order.model.Order;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for parent orders. */
public interface OrderRepository {

    Optional<Order> findById(UUID id);

    Optional<Order> findByOrderCode(String orderCode);

    Optional<Order> findByCheckoutIdempotencyKey(String idempotencyKey);

    Order save(Order order);
}
