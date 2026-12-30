package com.example.ecommerce.product.model;

import java.util.UUID;

/** Product listing owned by one shop and assigned to one category. */
public record Product(
        UUID id,
        UUID shopId,
        UUID categoryId,
        String name,
        String slug,
        String description,
        Status status) {

    public enum Status {
        DRAFT,
        ACTIVE,
        INACTIVE,
        ARCHIVED
    }
}
