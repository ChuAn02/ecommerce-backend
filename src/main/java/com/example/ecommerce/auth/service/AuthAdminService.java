package com.example.ecommerce.auth.service;

import com.example.ecommerce.auth.dto.PermissionRequest;
import com.example.ecommerce.auth.dto.PermissionResponse;
import com.example.ecommerce.auth.dto.RoleRequest;
import com.example.ecommerce.auth.dto.RoleResponse;
import com.example.ecommerce.common.exception.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthAdminService {
    private static final List<String> BUILT_IN_ROLES = List.of("ADMIN", "CUSTOMER", "SELLER");
    private final JdbcTemplate jdbc;

    public AuthAdminService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return jdbc.query("SELECT id, code, name FROM auth_roles ORDER BY code",
                (rs, row) -> new RoleResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")));
    }

    @Transactional(readOnly = true)
    public RoleResponse getRole(UUID roleId) {
        return role(roleId);
    }

    @Transactional
    public RoleResponse createRole(RoleRequest request) {
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO auth_roles (id, code, name) VALUES (?, ?, ?)",
                    id.toString(), request.code(), request.name().trim());
        } catch (DataIntegrityViolationException exception) {
            throw duplicate("ROLE_CODE_ALREADY_EXISTS", "Role code already exists");
        }
        return new RoleResponse(id, request.code(), request.name().trim());
    }

    @Transactional
    public RoleResponse updateRole(UUID roleId, RoleRequest request) {
        RoleResponse current = role(roleId);
        if (BUILT_IN_ROLES.contains(current.code()) && !current.code().equals(request.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "BUILT_IN_ROLE_CODE", "Built-in role codes cannot be changed");
        }
        try {
            jdbc.update("UPDATE auth_roles SET code = ?, name = ? WHERE id = ?",
                    request.code(), request.name().trim(), roleId.toString());
        } catch (DataIntegrityViolationException exception) {
            throw duplicate("ROLE_CODE_ALREADY_EXISTS", "Role code already exists");
        }
        return new RoleResponse(roleId, request.code(), request.name().trim());
    }

    @Transactional
    public void deleteRole(UUID roleId) {
        RoleResponse role = role(roleId);
        if (BUILT_IN_ROLES.contains(role.code())) {
            throw new ApiException(HttpStatus.CONFLICT, "BUILT_IN_ROLE", "Built-in roles cannot be deleted");
        }
        if (count("SELECT COUNT(*) FROM auth_user_roles WHERE role_id = ?", roleId) > 0
                || count("SELECT COUNT(*) FROM auth_role_permissions WHERE role_id = ?", roleId) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "ROLE_IN_USE", "Role is assigned to users or permissions");
        }
        jdbc.update("DELETE FROM auth_roles WHERE id = ?", roleId.toString());
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return jdbc.query("SELECT id, code, name FROM auth_permissions ORDER BY code",
                (rs, row) -> new PermissionResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")));
    }

    @Transactional(readOnly = true)
    public PermissionResponse getPermission(UUID permissionId) {
        return permission(permissionId);
    }

    @Transactional
    public PermissionResponse createPermission(PermissionRequest request) {
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("INSERT INTO auth_permissions (id, code, name) VALUES (?, ?, ?)",
                    id.toString(), request.code(), request.name().trim());
        } catch (DataIntegrityViolationException exception) {
            throw duplicate("PERMISSION_CODE_ALREADY_EXISTS", "Permission code already exists");
        }
        return new PermissionResponse(id, request.code(), request.name().trim());
    }

    @Transactional
    public PermissionResponse updatePermission(UUID permissionId, PermissionRequest request) {
        permission(permissionId);
        try {
            jdbc.update("UPDATE auth_permissions SET code = ?, name = ? WHERE id = ?",
                    request.code(), request.name().trim(), permissionId.toString());
        } catch (DataIntegrityViolationException exception) {
            throw duplicate("PERMISSION_CODE_ALREADY_EXISTS", "Permission code already exists");
        }
        return new PermissionResponse(permissionId, request.code(), request.name().trim());
    }

    @Transactional
    public void deletePermission(UUID permissionId) {
        permission(permissionId);
        if (count("SELECT COUNT(*) FROM auth_role_permissions WHERE permission_id = ?", permissionId) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "PERMISSION_IN_USE", "Permission is assigned to roles");
        }
        jdbc.update("DELETE FROM auth_permissions WHERE id = ?", permissionId.toString());
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> rolesForUser(UUID userId) {
        requireExists("SELECT COUNT(*) FROM auth_users WHERE id = ?", userId, "USER_NOT_FOUND", "User not found");
        return jdbc.query("SELECT r.id, r.code, r.name FROM auth_roles r JOIN auth_user_roles ur ON ur.role_id = r.id WHERE ur.user_id = ? ORDER BY r.code",
                (rs, row) -> new RoleResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")), userId.toString());
    }

    @Transactional
    public void assignRole(UUID userId, UUID roleId) {
        requireExists("SELECT COUNT(*) FROM auth_users WHERE id = ?", userId, "USER_NOT_FOUND", "User not found");
        role(roleId);
        jdbc.update("INSERT IGNORE INTO auth_user_roles (user_id, role_id) VALUES (?, ?)",
                userId.toString(), roleId.toString());
    }

    @Transactional
    public void removeRole(UUID userId, UUID roleId) {
        requireExists("SELECT COUNT(*) FROM auth_users WHERE id = ?", userId, "USER_NOT_FOUND", "User not found");
        role(roleId);
        int removed = jdbc.update("DELETE FROM auth_user_roles WHERE user_id = ? AND role_id = ?",
                userId.toString(), roleId.toString());
        if (removed == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "USER_ROLE_NOT_FOUND", "Role is not assigned to user");
        }
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> permissionsForRole(UUID roleId) {
        role(roleId);
        return jdbc.query("SELECT p.id, p.code, p.name FROM auth_permissions p JOIN auth_role_permissions rp ON rp.permission_id = p.id WHERE rp.role_id = ? ORDER BY p.code",
                (rs, row) -> new PermissionResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")), roleId.toString());
    }

    @Transactional
    public void assignPermission(UUID roleId, UUID permissionId) {
        role(roleId);
        permission(permissionId);
        jdbc.update("INSERT IGNORE INTO auth_role_permissions (role_id, permission_id) VALUES (?, ?)",
                roleId.toString(), permissionId.toString());
    }

    @Transactional
    public void removePermission(UUID roleId, UUID permissionId) {
        role(roleId);
        permission(permissionId);
        int removed = jdbc.update("DELETE FROM auth_role_permissions WHERE role_id = ? AND permission_id = ?",
                roleId.toString(), permissionId.toString());
        if (removed == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "ROLE_PERMISSION_NOT_FOUND",
                    "Permission is not assigned to role");
        }
    }

    private RoleResponse role(UUID id) {
        return jdbc.query("SELECT id, code, name FROM auth_roles WHERE id = ?",
                (rs, row) -> new RoleResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")), id.toString()).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ROLE_NOT_FOUND", "Role not found"));
    }

    private PermissionResponse permission(UUID id) {
        return jdbc.query("SELECT id, code, name FROM auth_permissions WHERE id = ?",
                (rs, row) -> new PermissionResponse(UUID.fromString(rs.getString("id")), rs.getString("code"),
                        rs.getString("name")), id.toString()).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PERMISSION_NOT_FOUND", "Permission not found"));
    }

    private long count(String sql, UUID id) {
        Long count = jdbc.queryForObject(sql, Long.class, id.toString());
        return count == null ? 0 : count;
    }

    private void requireExists(String sql, UUID id, String code, String message) {
        if (count(sql, id) == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, code, message);
        }
    }

    private ApiException duplicate(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
