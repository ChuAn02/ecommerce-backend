package com.example.ecommerce.common.idempotency;

import com.example.ecommerce.common.api.ApiResponse;
import com.example.ecommerce.common.exception.ApiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IdempotencyService {
    private static final Pattern KEY_FORMAT = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private static final String CLAIM = """
            INSERT INTO api_idempotency_requests (actor_id, operation, idempotency_key, claim_id, request_hash)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE claim_id = claim_id
            """;
    private static final String READ = """
            SELECT claim_id, request_hash, response_status, response_body
            FROM api_idempotency_requests
            WHERE actor_id = ? AND operation = ? AND idempotency_key = ?
            FOR UPDATE
            """;
    private static final String COMPLETE = """
            UPDATE api_idempotency_requests SET response_status = ?, response_body = ?, completed_at = CURRENT_TIMESTAMP(6)
            WHERE actor_id = ? AND operation = ? AND idempotency_key = ? AND claim_id = ?
            """;

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public IdempotencyService(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    /** Runs the database work and stores its response in the same transaction. */
    @Transactional
    public <T> IdempotentResult<T> execute(UUID actorId, IdempotencyOperation operation, String key,
            Object request, Class<T> responseType, Supplier<IdempotentResult<T>> work) {
        if (actorId == null || operation == null || key == null || !KEY_FORMAT.matcher(key).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key must contain 1 to 128 letters, digits, dots, underscores, colons or hyphens");
        }
        String hash = fingerprint(request);
        String claimId = UUID.randomUUID().toString();
        String actor = actorId.toString();
        String scope = operation.name();

        // The unique key serializes concurrent requests for this actor and operation.
        jdbc.update(CLAIM, actor, scope, key, claimId, hash);
        StoredRequest stored = jdbc.queryForObject(READ, (rs, row) -> new StoredRequest(
                rs.getString("claim_id"), rs.getString("request_hash"),
                rs.getObject("response_status", Integer.class), rs.getString("response_body")), actor, scope, key);
        if (stored == null) {
            throw new IllegalStateException("Idempotency claim was not found");
        }
        if (!stored.requestHash().equals(hash)) {
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                    "Idempotency-Key was already used with a different request");
        }
        if (!stored.claimId().equals(claimId)) {
            if (stored.status() == null || stored.body() == null) {
                throw new ApiException(HttpStatus.CONFLICT, "REQUEST_IN_PROGRESS", "Request is still in progress");
            }
            return new IdempotentResult<>(stored.status(), readResponse(stored.body(), responseType));
        }

        IdempotentResult<T> result = work.get();
        int updated = jdbc.update(COMPLETE, result.status(), writeResponse(result.body()), actor, scope, key, claimId);
        if (updated != 1) {
            throw new IllegalStateException("Idempotency claim could not be completed");
        }
        return result;
    }

    private String fingerprint(Object request) {
        try {
            byte[] bytes = mapper.writeValueAsBytes(sorted(mapper.valueToTree(request)));
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (JsonProcessingException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Could not fingerprint request", exception);
        }
    }

    private JsonNode sorted(JsonNode node) {
        if (node.isObject()) {
            ObjectNode result = mapper.createObjectNode();
            TreeSet<String> names = new TreeSet<>();
            node.fieldNames().forEachRemaining(names::add);
            names.forEach(name -> result.set(name, sorted(node.get(name))));
            return result;
        }
        if (node.isArray()) {
            ArrayNode result = mapper.createArrayNode();
            node.forEach(value -> result.add(sorted(value)));
            return result;
        }
        return node;
    }

    private String writeResponse(ApiResponse<?> response) {
        try {
            return mapper.writeValueAsString(response);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not store response", exception);
        }
    }

    private <T> ApiResponse<T> readResponse(String body, Class<T> responseType) {
        try {
            var type = mapper.getTypeFactory().constructParametricType(ApiResponse.class, responseType);
            return mapper.readValue(body, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not read stored response", exception);
        }
    }

    record StoredRequest(String claimId, String requestHash, Integer status, String body) {
    }
}
