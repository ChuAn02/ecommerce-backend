package com.example.ecommerce.payment.repository;

import com.example.ecommerce.payment.model.Payment;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for payments. */
public interface PaymentRepository {

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByProviderTransactionId(String transactionId);

    Payment save(Payment payment);
}
