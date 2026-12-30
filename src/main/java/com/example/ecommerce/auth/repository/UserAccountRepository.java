package com.example.ecommerce.auth.repository;

import com.example.ecommerce.auth.model.UserAccount;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for authentication accounts. */
public interface UserAccountRepository {

    Optional<UserAccount> findById(UUID id);

    Optional<UserAccount> findByEmail(String email);

    UserAccount save(UserAccount account);
}
