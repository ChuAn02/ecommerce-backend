package com.example.ecommerce.seller.repository;

import com.example.ecommerce.seller.model.SellerBankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SellerBankAccountRepository extends JpaRepository<SellerBankAccount, UUID> {
}
