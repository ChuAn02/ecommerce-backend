package com.example.ecommerce.promotion.repository;

import com.example.ecommerce.promotion.model.VoucherUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VoucherUsageRepository extends JpaRepository<VoucherUsage, UUID> {
}
