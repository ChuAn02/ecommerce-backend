package com.example.ecommerce.cart.repository;

import com.example.ecommerce.cart.model.Cart;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for customer carts. */
public interface CartRepository {

    Optional<Cart> findById(UUID id);

    Optional<Cart> findActiveByUserId(UUID userId);

    Cart save(Cart cart);
}
