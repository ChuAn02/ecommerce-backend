package com.example.ecommerce.auth.service;

import com.example.ecommerce.auth.dto.AuthTokenResponse;
import com.example.ecommerce.auth.dto.RegisterRequest;
import com.example.ecommerce.auth.dto.RegistrationResponse;
import com.example.ecommerce.auth.model.AuthUser;
import com.example.ecommerce.auth.repository.AuthUserRepository;
import com.example.ecommerce.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Duration EMAIL_TOKEN_TTL = Duration.ofHours(24);
    private static final Duration PASSWORD_TOKEN_TTL = Duration.ofHours(1);
    private final JdbcTemplate jdbc;
    private final AuthUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokens;
    private final AuthEmailService emailService;
    private final Duration refreshTokenTtl;

    public AuthService(JdbcTemplate jdbc, AuthUserRepository users, PasswordEncoder passwordEncoder,
            JwtTokenService tokens, AuthEmailService emailService,
            @Value("${auth.refresh-token-ttl:P30D}") Duration refreshTokenTtl) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.emailService = emailService;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public RegistrationResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.findByEmail(email) != null) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email is already registered");
        }
        requireBcryptCompatible(request.password());
        AuthUser user;
        try {
            user = users.create(email, passwordEncoder.encode(request.password()), request.fullName());
        } catch (DuplicateKeyException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email is already registered");
        }
        users.assignCustomerRole(user.id());
        String token = createActionToken(user.id(), "VERIFY_EMAIL", EMAIL_TOKEN_TTL);
        emailService.sendVerification(email, token);
        return new RegistrationResponse(user.id(), email, false);
    }

    @Transactional
    public AuthTokenResponse login(String emailInput, String password) {
        AuthUser user = users.findByEmail(normalizeEmail(emailInput));
        if (user == null || !passwordEncoder.matches(password, user.passwordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email or password is incorrect");
        }
        requireActive(user);
        if (!user.emailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Verify your email before signing in");
        }
        return issueSession(user);
    }

    @Transactional
    public AuthTokenResponse refresh(String refreshToken) {
        String hash = tokens.hash(refreshToken);
        var rows = jdbc.query("SELECT id, user_id, expires_at, revoked_at FROM auth_refresh_tokens WHERE token_hash = ? FOR UPDATE",
                (rs, row) -> new RefreshTokenRow(rs.getString("id"), UUID.fromString(rs.getString("user_id")),
                        rs.getTimestamp("expires_at").toInstant(), rs.getTimestamp("revoked_at")), hash);
        if (rows.isEmpty()) {
            throw invalidRefreshToken();
        }
        RefreshTokenRow stored = rows.getFirst();
        if (stored.revokedAt() != null || !stored.expiresAt().isAfter(Instant.now())) {
            throw invalidRefreshToken();
        }
        AuthUser user = users.findById(stored.userId());
        if (user == null || !user.emailVerified() || !"ACTIVE".equals(user.status())) {
            throw invalidRefreshToken();
        }
        jdbc.update("UPDATE auth_refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(6) WHERE id = ? AND revoked_at IS NULL",
                stored.id());
        return issueSession(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        jdbc.update("UPDATE auth_refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(6) WHERE token_hash = ? AND revoked_at IS NULL",
                tokens.hash(refreshToken));
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        ActionToken token = findActionToken(rawToken, "VERIFY_EMAIL");
        users.markEmailVerified(token.userId());
        consumeActionToken(token.id());
    }

    @Transactional
    public void forgotPassword(String emailInput) {
        AuthUser user = users.findByEmail(normalizeEmail(emailInput));
        if (user == null || !"ACTIVE".equals(user.status())) {
            return;
        }
        String token = createActionToken(user.id(), "RESET_PASSWORD", PASSWORD_TOKEN_TTL);
        emailService.sendPasswordReset(user.email(), token);
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        requireBcryptCompatible(newPassword);
        ActionToken token = findActionToken(rawToken, "RESET_PASSWORD");
        users.updatePassword(token.userId(), passwordEncoder.encode(newPassword));
        consumeActionToken(token.id());
        jdbc.update("UPDATE auth_refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(6) WHERE user_id = ? AND revoked_at IS NULL",
                token.userId().toString());
    }

    private AuthTokenResponse issueSession(AuthUser user) {
        String refreshToken = tokens.createOpaqueToken();
        Instant expiresAt = Instant.now().plus(refreshTokenTtl);
        jdbc.update("INSERT INTO auth_refresh_tokens (id, user_id, token_hash, expires_at) VALUES (?, ?, ?, ?)",
                UUID.randomUUID().toString(), user.id().toString(), tokens.hash(refreshToken), Timestamp.from(expiresAt));
        return new AuthTokenResponse(user.id(), user.email(), tokens.createAccessToken(user.id()), refreshToken,
                "Bearer", tokens.accessTokenTtlSeconds());
    }

    private String createActionToken(UUID userId, String action, Duration ttl) {
        jdbc.update("UPDATE auth_action_tokens SET consumed_at = CURRENT_TIMESTAMP(6) WHERE user_id = ? AND action = ? AND consumed_at IS NULL",
                userId.toString(), action);
        String rawToken = tokens.createOpaqueToken();
        jdbc.update("INSERT INTO auth_action_tokens (id, user_id, token_hash, action, expires_at) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(), userId.toString(), tokens.hash(rawToken), action,
                Timestamp.from(Instant.now().plus(ttl)));
        return rawToken;
    }

    private ActionToken findActionToken(String rawToken, String action) {
        var rows = jdbc.query("SELECT id, user_id, expires_at, consumed_at FROM auth_action_tokens WHERE token_hash = ? AND action = ? FOR UPDATE",
                (rs, row) -> new ActionToken(rs.getString("id"), UUID.fromString(rs.getString("user_id")),
                        rs.getTimestamp("expires_at").toInstant(), rs.getTimestamp("consumed_at")),
                tokens.hash(rawToken), action);
        if (rows.isEmpty()) {
            throw invalidActionToken();
        }
        ActionToken token = rows.getFirst();
        if (token.consumedAt() != null || !token.expiresAt().isAfter(Instant.now())) {
            throw invalidActionToken();
        }
        return token;
    }

    private void consumeActionToken(String id) {
        jdbc.update("UPDATE auth_action_tokens SET consumed_at = CURRENT_TIMESTAMP(6) WHERE id = ?", id);
    }

    private void requireActive(AuthUser user) {
        if (!"ACTIVE".equals(user.status())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE", "Account is not active");
        }
    }

    private void requireBcryptCompatible(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired");
    }

    private ApiException invalidActionToken() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OR_EXPIRED_TOKEN", "Token is invalid or expired");
    }

    private record RefreshTokenRow(String id, UUID userId, Instant expiresAt, Timestamp revokedAt) {
    }

    private record ActionToken(String id, UUID userId, Instant expiresAt, Timestamp consumedAt) {
    }
}
