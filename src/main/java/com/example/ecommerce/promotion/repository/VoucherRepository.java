package com.example.ecommerce.promotion.repository;

import com.example.ecommerce.promotion.model.Voucher;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for vouchers. */
public interface VoucherRepository {

    Optional<Voucher> findById(UUID id);

    Optional<Voucher> findByCode(String code);

    Voucher save(Voucher voucher);
}
