package com.example.ecommerce.promotion.repository;

import com.example.ecommerce.promotion.model.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VoucherRepository extends JpaRepository<Voucher, UUID> {
}
