package com.example.ecommerce.inventory.repository;

import com.example.ecommerce.inventory.model.Inventory;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for stock balances. */
public interface InventoryRepository {

    Optional<Inventory> findByVariantIdAndWarehouseId(UUID variantId, UUID warehouseId);

    Inventory save(Inventory inventory);
}
