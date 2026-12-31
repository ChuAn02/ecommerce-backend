package com.example.ecommerce.common.idempotency;

import com.example.ecommerce.common.api.ApiResponse;
import org.springframework.http.ResponseEntity;

public record IdempotentResult<T>(int status, ApiResponse<T> body) {
    public IdempotentResult {
        if (status < 200 || status >= 300 || status == 204 || status == 205 || body == null || !body.success()) {
            throw new IllegalArgumentException("An idempotent result must contain a successful response body");
        }
    }

    public ResponseEntity<ApiResponse<T>> toResponseEntity() {
        return ResponseEntity.status(status).body(body);
    }
}
