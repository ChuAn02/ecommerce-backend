package com.example.ecommerce.user.repository;

import com.example.ecommerce.user.model.UserProfile;
import java.util.Optional;
import java.util.UUID;

/** Domain persistence port for user profiles. */
public interface UserProfileRepository {

    Optional<UserProfile> findById(UUID id);

    Optional<UserProfile> findByAuthUserId(UUID authUserId);

    UserProfile save(UserProfile profile);
}
