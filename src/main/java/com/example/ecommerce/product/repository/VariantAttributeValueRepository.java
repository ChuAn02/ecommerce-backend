package com.example.ecommerce.product.repository;

import com.example.ecommerce.product.model.VariantAttributeValue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VariantAttributeValueRepository extends JpaRepository<VariantAttributeValue, UUID> {
}
