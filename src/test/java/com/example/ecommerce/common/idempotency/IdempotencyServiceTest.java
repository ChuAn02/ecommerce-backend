package com.example.ecommerce.common.idempotency;

import com.example.ecommerce.common.api.ApiResponse;
import com.example.ecommerce.common.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdempotencyServiceTest {
    private final IdempotencyService service = new IdempotencyService(new MemoryJdbc(),
            new ObjectMapper().registerModule(new JavaTimeModule())
                    .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));

    @Test
    void replaysTheOriginalResponseForEquivalentRequests() {
        UUID actor = UUID.randomUUID();
        AtomicInteger calls = new AtomicInteger();
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("address", "A");
        first.put("voucher", "B");
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("voucher", "B");
        second.put("address", "A");
        var original = service.execute(actor, IdempotencyOperation.CHECKOUT, "key-1", first, String.class,
                () -> new IdempotentResult<>(201, ApiResponse.success("order-" + calls.incrementAndGet())));
        var replay = service.execute(actor, IdempotencyOperation.CHECKOUT, "key-1", second, String.class,
                () -> new IdempotentResult<>(201, ApiResponse.success("order-" + calls.incrementAndGet())));
        assertEquals(original, replay);
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsChangedRequestsAndInvalidKeys() {
        UUID actor = UUID.randomUUID();
        service.execute(actor, IdempotencyOperation.PAYMENT, "key-2", Map.of("order", "A"), String.class,
                () -> new IdempotentResult<>(201, ApiResponse.success("payment")));
        ApiException conflict = assertThrows(ApiException.class, () -> service.execute(actor,
                IdempotencyOperation.PAYMENT, "key-2", Map.of("order", "B"), String.class,
                () -> new IdempotentResult<>(201, ApiResponse.success("unexpected"))));
        assertEquals("IDEMPOTENCY_KEY_REUSED", conflict.code());
        ApiException invalid = assertThrows(ApiException.class, () -> service.execute(actor,
                IdempotencyOperation.PAYMENT, " ", Map.of(), String.class,
                () -> new IdempotentResult<>(201, ApiResponse.success("unexpected"))));
        assertEquals("INVALID_IDEMPOTENCY_KEY", invalid.code());
    }

    @Test
    void scopesKeysByActorAndOperation() {
        UUID actor = UUID.randomUUID();
        var work = (java.util.function.Supplier<IdempotentResult<String>>)
                () -> new IdempotentResult<>(201, ApiResponse.success("created"));
        service.execute(actor, IdempotencyOperation.CHECKOUT, "shared", Map.of(), String.class, work);
        service.execute(actor, IdempotencyOperation.PAYMENT, "shared", Map.of(), String.class, work);
        service.execute(UUID.randomUUID(), IdempotencyOperation.CHECKOUT, "shared", Map.of(), String.class, work);
    }

    // This fake checks service behavior without requiring a running MySQL instance.
    private static class MemoryJdbc extends JdbcTemplate {
        private final Map<String, Map<String, Object>> rows = new HashMap<>();

        @Override
        public int update(String sql, Object... args) {
            if (sql.stripLeading().startsWith("INSERT")) {
                String key = key(args[0], args[1], args[2]);
                if (rows.containsKey(key)) {
                    return 0;
                }
                Map<String, Object> row = new HashMap<>();
                row.put("claim_id", args[3]);
                row.put("request_hash", args[4]);
                rows.put(key, row);
                return 1;
            }
            Map<String, Object> row = rows.get(key(args[2], args[3], args[4]));
            if (row == null || !row.get("claim_id").equals(args[5])) {
                return 0;
            }
            row.put("response_status", args[0]);
            row.put("response_body", args[1]);
            return 1;
        }

        @Override
        public <T> T queryForObject(String sql, RowMapper<T> mapper, Object... args) {
            Map<String, Object> row = rows.get(key(args[0], args[1], args[2]));
            try {
                ResultSet result = mock(ResultSet.class);
                when(result.getString("claim_id")).thenReturn((String) row.get("claim_id"));
                when(result.getString("request_hash")).thenReturn((String) row.get("request_hash"));
                when(result.getString("response_body")).thenReturn((String) row.get("response_body"));
                when(result.getObject("response_status", Integer.class)).thenReturn((Integer) row.get("response_status"));
                return mapper.mapRow(result, 0);
            } catch (SQLException exception) {
                throw new IllegalStateException(exception);
            }
        }

        private String key(Object actor, Object operation, Object key) {
            return actor + "|" + operation + "|" + key;
        }
    }
}
