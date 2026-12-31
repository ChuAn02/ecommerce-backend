package com.example.ecommerce.auth.repository;

import com.example.ecommerce.auth.model.AuthUser;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AuthUserRepository {
    private final JdbcTemplate jdbc;

    public AuthUserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public AuthUser findByEmail(String email) {
        return jdbc.query("SELECT id, email, password_hash, status, email_verified FROM auth_users WHERE email = ?",
                (rs, row) -> new AuthUser(UUID.fromString(rs.getString("id")), rs.getString("email"),
                        rs.getString("password_hash"), rs.getString("status"), rs.getBoolean("email_verified")),
                email).stream().findFirst().orElse(null);
    }

    public AuthUser findById(UUID id) {
        return jdbc.query("SELECT id, email, password_hash, status, email_verified FROM auth_users WHERE id = ?",
                (rs, row) -> new AuthUser(UUID.fromString(rs.getString("id")), rs.getString("email"),
                        rs.getString("password_hash"), rs.getString("status"), rs.getBoolean("email_verified")),
                id.toString()).stream().findFirst().orElse(null);
    }

    public List<String> findAuthorities(UUID userId) {
        return jdbc.query("""
                SELECT CONCAT('ROLE_', r.code) AS authority
                FROM auth_roles r
                JOIN auth_user_roles ur ON ur.role_id = r.id
                JOIN auth_users u ON u.id = ur.user_id
                WHERE ur.user_id = ? AND u.status = 'ACTIVE' AND u.email_verified = TRUE
                UNION
                SELECT CONCAT('PERM_', p.code) AS authority
                FROM auth_permissions p
                JOIN auth_role_permissions rp ON rp.permission_id = p.id
                JOIN auth_user_roles ur ON ur.role_id = rp.role_id
                JOIN auth_users u ON u.id = ur.user_id
                WHERE ur.user_id = ? AND u.status = 'ACTIVE' AND u.email_verified = TRUE
                ORDER BY authority
                """, (rs, row) -> rs.getString("authority"), userId.toString(), userId.toString());
    }

    public AuthUser create(String email, String passwordHash, String fullName) {
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO auth_users (id, email, password_hash, status, email_verified) VALUES (?, ?, ?, 'ACTIVE', FALSE)",
                    id.toString(), email, passwordHash);
        } catch (DuplicateKeyException exception) {
            throw exception;
        }
        if (fullName != null && !fullName.isBlank()) {
            jdbc.update("INSERT INTO user_profiles (id, auth_user_id, full_name) VALUES (?, ?, ?)",
                    UUID.randomUUID().toString(), id.toString(), fullName.trim());
        }
        return new AuthUser(id, email, passwordHash, "ACTIVE", false);
    }

    public void assignCustomerRole(UUID userId) {
        int inserted = jdbc.update("""
                INSERT INTO auth_user_roles (user_id, role_id)
                SELECT ?, id FROM auth_roles WHERE code = 'CUSTOMER'
                """, userId.toString());
        if (inserted != 1) {
            throw new IllegalStateException("The CUSTOMER role must exist before registering users");
        }
    }

    public void markEmailVerified(UUID userId) {
        jdbc.update("UPDATE auth_users SET email_verified = TRUE WHERE id = ?", userId.toString());
    }

    public void updatePassword(UUID userId, String passwordHash) {
        jdbc.update("UPDATE auth_users SET password_hash = ? WHERE id = ?", passwordHash, userId.toString());
    }
}
