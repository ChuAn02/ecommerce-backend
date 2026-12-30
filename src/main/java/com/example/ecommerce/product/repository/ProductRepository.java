package com.example.ecommerce.product.repository;

import com.example.ecommerce.product.model.Product;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for product aggregates. */
public interface ProductRepository {

    Optional<Product> findById(UUID id);

    Optional<Product> findByShopIdAndSlug(UUID shopId, String slug);

    Product save(Product product);
}
