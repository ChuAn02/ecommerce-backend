package com.example.ecommerce.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_.:-]{1,99}") String code,
        @NotBlank @Size(max = 150) String name) {
}
