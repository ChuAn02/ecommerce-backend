package com.example.ecommerce.payment.repository;

import com.example.ecommerce.payment.model.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RefundRepository extends JpaRepository<Refund, UUID> {
}
