package com.example.ecommerce.seller.repository;

import com.example.ecommerce.seller.model.Seller;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SellerRepository extends JpaRepository<Seller, UUID> {
}
