package com.example.ecommerce.seller.repository;

import com.example.ecommerce.seller.model.Seller;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for seller accounts. */
public interface SellerRepository {

    Optional<Seller> findById(UUID id);

    Optional<Seller> findByUserId(UUID userId);

    Seller save(Seller seller);
}
