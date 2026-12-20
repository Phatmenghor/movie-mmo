package com.movie.features.auth.controller;

import com.movie.features.auth.constant.StaffRoles;
import com.movie.features.auth.dto.filter.UserFilterRequest;
import com.movie.features.auth.dto.request.UserCreate;
import com.movie.features.auth.dto.request.UserUpdate;
import com.movie.features.auth.dto.response.PasswordResetResponse;
import com.movie.features.auth.dto.response.UserResponse;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.security.Security;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize(StaffRoles.ADMIN_ONLY)
@RequiredArgsConstructor
public class AdminUserController {
    private final AdministrationService service;

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<UserResponse>> search(
            @Valid @RequestBody UserFilterRequest filter) {
        return ApiResponse.success("Users retrieved successfully", service.searchUsers(filter));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> get(@PathVariable UUID id) {
        return ApiResponse.success("User retrieved successfully", service.getUser(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Audited(action = "CREATE", entityType = "USER")
    public ApiResponse<UserResponse> create(
            @Valid @RequestBody UserCreate body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("User created successfully", service.createUser(body, actor));
    }

    @PutMapping("/{id}")
    @Audited(action = "UPDATE", entityType = "USER", idArgument = 0)
    public ApiResponse<UserResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UserUpdate body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success(
                "User updated successfully", service.updateUser(id, body, actor));
    }

    @DeleteMapping("/{id}")
    @Audited(action = "DELETE", entityType = "USER", idArgument = 0)
    public ApiResponse<UserResponse> delete(
            @PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("User deleted successfully", service.deleteUser(id, actor));
    }

    @PostMapping("/{id}/reset-password")
    @Audited(action = "PASSWORD_RESET", entityType = "USER", idArgument = 0)
    public ResponseEntity<ApiResponse<PasswordResetResponse>> resetPassword(
            @PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Password reset successfully", service.resetPassword(id, actor)));
    }

    @PostMapping("/{id}/revoke-sessions")
    @Audited(action = "REVOKE_SESSIONS", entityType = "USER", idArgument = 0)
    public ApiResponse<UserResponse> revokeSessions(
            @PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Sessions revoked", service.revokeSessions(id, actor));
    }
}
