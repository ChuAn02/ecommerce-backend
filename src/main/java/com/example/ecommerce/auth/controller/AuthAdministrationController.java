package com.example.ecommerce.auth.controller;

import com.example.ecommerce.auth.dto.PermissionRequest;
import com.example.ecommerce.auth.dto.PermissionResponse;
import com.example.ecommerce.auth.dto.RoleRequest;
import com.example.ecommerce.auth.dto.RoleResponse;
import com.example.ecommerce.auth.service.AuthAdminService;
import com.example.ecommerce.common.api.ApiPaths;
import com.example.ecommerce.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/auth")
@PreAuthorize("hasRole('ADMIN')")
public class AuthAdministrationController {
    private final AuthAdminService administration;

    public AuthAdministrationController(AuthAdminService administration) {
        this.administration = administration;
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleResponse>> listRoles() {
        return ApiResponse.success(administration.listRoles());
    }

    @PostMapping("/roles")
    public ResponseEntity<ApiResponse<RoleResponse>> createRole(@Valid @RequestBody RoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(administration.createRole(request)));
    }

    @GetMapping("/roles/{roleId}")
    public ApiResponse<RoleResponse> getRole(@PathVariable UUID roleId) {
        return ApiResponse.success(administration.getRole(roleId));
    }

    @PatchMapping("/roles/{roleId}")
    public ApiResponse<RoleResponse> updateRole(@PathVariable UUID roleId,
            @Valid @RequestBody RoleRequest request) {
        return ApiResponse.success(administration.updateRole(roleId, request));
    }

    @DeleteMapping("/roles/{roleId}")
    public ApiResponse<Void> deleteRole(@PathVariable UUID roleId) {
        administration.deleteRole(roleId);
        return ApiResponse.success(null);
    }

    @GetMapping("/permissions")
    public ApiResponse<List<PermissionResponse>> listPermissions() {
        return ApiResponse.success(administration.listPermissions());
    }

    @PostMapping("/permissions")
    public ResponseEntity<ApiResponse<PermissionResponse>> createPermission(
            @Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(administration.createPermission(request)));
    }

    @GetMapping("/permissions/{permissionId}")
    public ApiResponse<PermissionResponse> getPermission(@PathVariable UUID permissionId) {
        return ApiResponse.success(administration.getPermission(permissionId));
    }

    @PatchMapping("/permissions/{permissionId}")
    public ApiResponse<PermissionResponse> updatePermission(@PathVariable UUID permissionId,
            @Valid @RequestBody PermissionRequest request) {
        return ApiResponse.success(administration.updatePermission(permissionId, request));
    }

    @DeleteMapping("/permissions/{permissionId}")
    public ApiResponse<Void> deletePermission(@PathVariable UUID permissionId) {
        administration.deletePermission(permissionId);
        return ApiResponse.success(null);
    }

    @GetMapping("/users/{userId}/roles")
    public ApiResponse<List<RoleResponse>> rolesForUser(@PathVariable UUID userId) {
        return ApiResponse.success(administration.rolesForUser(userId));
    }

    @PutMapping("/users/{userId}/roles/{roleId}")
    public ApiResponse<Void> assignRole(@PathVariable UUID userId, @PathVariable UUID roleId) {
        administration.assignRole(userId, roleId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/users/{userId}/roles/{roleId}")
    public ApiResponse<Void> removeRole(@PathVariable UUID userId, @PathVariable UUID roleId) {
        administration.removeRole(userId, roleId);
        return ApiResponse.success(null);
    }

    @GetMapping("/roles/{roleId}/permissions")
    public ApiResponse<List<PermissionResponse>> permissionsForRole(@PathVariable UUID roleId) {
        return ApiResponse.success(administration.permissionsForRole(roleId));
    }

    @PutMapping("/roles/{roleId}/permissions/{permissionId}")
    public ApiResponse<Void> assignPermission(@PathVariable UUID roleId, @PathVariable UUID permissionId) {
        administration.assignPermission(roleId, permissionId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/roles/{roleId}/permissions/{permissionId}")
    public ApiResponse<Void> removePermission(@PathVariable UUID roleId, @PathVariable UUID permissionId) {
        administration.removePermission(roleId, permissionId);
        return ApiResponse.success(null);
    }
}
