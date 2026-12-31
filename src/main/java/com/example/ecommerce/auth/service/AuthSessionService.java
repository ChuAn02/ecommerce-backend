package com.example.ecommerce.auth.service;

import com.example.ecommerce.auth.dto.SessionResponse;
import com.example.ecommerce.common.exception.ApiException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthSessionService {
    private final JdbcTemplate jdbc;

    public AuthSessionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> list(UUID userId) {
        return jdbc.query("""
                SELECT id, created_at, expires_at
                FROM auth_refresh_tokens
                WHERE user_id = ? AND revoked_at IS NULL AND expires_at > CURRENT_TIMESTAMP(6)
                ORDER BY created_at DESC
                """, (rs, row) -> new SessionResponse(UUID.fromString(rs.getString("id")),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("expires_at").toInstant()), userId.toString());
    }

    @Transactional
    public void revoke(UUID userId, UUID sessionId) {
        int updated = jdbc.update("""
                UPDATE auth_refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(6)
                WHERE id = ? AND user_id = ? AND revoked_at IS NULL
                """, sessionId.toString(), userId.toString());
        if (updated == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Session not found");
        }
    }

    @Transactional
    public int revokeAll(UUID userId) {
        return jdbc.update("""
                UPDATE auth_refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(6)
                WHERE user_id = ? AND revoked_at IS NULL
                """, userId.toString());
    }
}
