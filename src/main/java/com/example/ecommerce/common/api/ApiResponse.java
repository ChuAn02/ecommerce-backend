package com.example.ecommerce.common.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

public record ApiResponse<T>(boolean success, String code, String message, T data,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "SUCCESS", "Request successful", data, Instant.now());
    }

    public static <T> ApiResponse<T> failure(String code, String message) {
        return new ApiResponse<>(false, code, message, null, Instant.now());
    }
}
