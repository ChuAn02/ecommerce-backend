package com.example.ecommerce.auth.dto;

import java.util.UUID;

public record RoleResponse(UUID id, String code, String name) {
}
