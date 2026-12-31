package com.example.ecommerce.auth.dto;

import java.util.UUID;

public record PermissionResponse(UUID id, String code, String name) {
}
