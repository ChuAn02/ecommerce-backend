package com.example.ecommerce.inventory.repository;

import com.example.ecommerce.inventory.model.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
}
