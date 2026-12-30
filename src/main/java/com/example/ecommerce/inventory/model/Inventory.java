package com.example.ecommerce.inventory.model;

import java.util.UUID;

/** Stock totals for one product variant at one warehouse. */
public record Inventory(
        UUID id,
        UUID variantId,
        UUID warehouseId,
        int totalQuantity,
        int reservedQuantity,
        long version) {

    public Inventory {
        if (totalQuantity < 0 || reservedQuantity < 0 || reservedQuantity > totalQuantity) {
            throw new IllegalArgumentException("Inventory quantities are inconsistent");
        }
    }

    public int availableQuantity() {
        return totalQuantity - reservedQuantity;
    }
}
