package com.example.ecommerce.auth.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {
    private static final String HEADER = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private final byte[] secret;
    private final Duration accessTokenTtl;
    private final ObjectMapper mapper;
    private final SecureRandom random = new SecureRandom();

    public JwtTokenService(@Value("${auth.jwt.secret}") String secret,
            @Value("${auth.jwt.access-token-ttl:PT15M}") Duration accessTokenTtl, ObjectMapper mapper) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalArgumentException("AUTH_JWT_SECRET must be at least 32 bytes");
        }
        this.accessTokenTtl = accessTokenTtl;
        this.mapper = mapper;
    }

    public String createAccessToken(UUID userId) {
        Instant now = Instant.now();
        try {
            String payload = ENCODER.encodeToString(mapper.writeValueAsBytes(Map.of(
                    "sub", userId.toString(), "iat", now.getEpochSecond(), "exp", now.plus(accessTokenTtl).getEpochSecond())));
            String unsigned = HEADER + "." + payload;
            return unsigned + "." + ENCODER.encodeToString(sign(unsigned));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not create access token", exception);
        }
    }

    public UUID parseAccessToken(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(parts[0])) {
                return null;
            }
            String unsigned = parts[0] + "." + parts[1];
            if (!MessageDigest.isEqual(sign(unsigned), DECODER.decode(parts[2]))) {
                return null;
            }
            JsonNode payload = mapper.readTree(DECODER.decode(parts[1]));
            if (!payload.hasNonNull("sub") || !payload.hasNonNull("exp")
                    || payload.get("exp").asLong() <= Instant.now().getEpochSecond()) {
                return null;
            }
            return UUID.fromString(payload.get("sub").asText());
        } catch (IllegalArgumentException | IOException exception) {
            return null;
        }
    }

    public String createOpaqueToken() {
        byte[] token = new byte[48];
        random.nextBytes(token);
        return ENCODER.encodeToString(token);
    }

    public String hash(String token) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    public long accessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Could not sign access token", exception);
        }
    }
}
