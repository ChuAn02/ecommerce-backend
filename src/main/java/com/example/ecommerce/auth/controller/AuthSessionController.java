package com.example.ecommerce.auth.controller;

import com.example.ecommerce.auth.dto.MessageResponse;
import com.example.ecommerce.auth.dto.SessionResponse;
import com.example.ecommerce.auth.service.AuthSessionService;
import com.example.ecommerce.common.api.ApiPaths;
import com.example.ecommerce.common.api.ApiResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.V1 + "/auth/sessions")
public class AuthSessionController {
    private final AuthSessionService sessions;

    public AuthSessionController(AuthSessionService sessions) {
        this.sessions = sessions;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SessionResponse>>> list(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(ApiResponse.success(sessions.list(userId)));
    }

    @DeleteMapping("/{sessionId}")
    public ApiResponse<Void> revoke(@AuthenticationPrincipal UUID userId, @PathVariable UUID sessionId) {
        sessions.revoke(userId, sessionId);
        return ApiResponse.success(null);
    }

    @DeleteMapping
    public ApiResponse<MessageResponse> revokeAll(@AuthenticationPrincipal UUID userId) {
        int revoked = sessions.revokeAll(userId);
        return ApiResponse.success(new MessageResponse("Revoked " + revoked + " refresh token session(s)"));
    }
}
