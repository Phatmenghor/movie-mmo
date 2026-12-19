package com.movie.features.auth.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.Security;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.dto.RoleDtos.*;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class AdminUserController {
    private final AdministrationService service;

    public AdminUserController(AdministrationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/admin/users/{id}")
    public ApiResponse<Map<String, Object>> getUser(@PathVariable UUID id) {
        return service.getUser(service.resolveUser(id));
    }

    @GetMapping("/api/admin/users")
    public List<Map<String, Object>> legacyUsers() {
        return service.legacyUsers();
    }

    @PostMapping("/api/v1/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Map<String, Object>> createUser(@Valid @RequestBody UserCreate body, @AuthenticationPrincipal Security.Principal actor) {
        return service.createUser(body, actor);
    }

    @PostMapping("/api/admin/users")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> legacyCreate(@RequestBody LegacyUser body, @AuthenticationPrincipal Security.Principal actor) {
        return service.legacyCreate(body, actor);
    }

    @PutMapping("/api/v1/admin/users/{id}")
    public ApiResponse<Map<String, Object>> updateUser(@PathVariable UUID id, @RequestBody JsonNode body, @AuthenticationPrincipal Security.Principal actor) {
        return service.updateUser(service.resolveUser(id), body, actor);
    }

    @PutMapping("/api/admin/users/{id}")
    public Map<String, Object> legacyUpdate(@PathVariable long id, @RequestBody LegacyUser body, @AuthenticationPrincipal Security.Principal actor) {
        return service.legacyUpdate(id, body, actor);
    }

    @DeleteMapping("/api/v1/admin/users/{id}")
    public org.springframework.http.ResponseEntity<?> deleteUser(@PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor, jakarta.servlet.http.HttpServletRequest request) {
        return service.deleteUser(service.resolveUser(id), actor, request);
    }

    @DeleteMapping("/api/admin/users/{id}")
    public org.springframework.http.ResponseEntity<?> legacyDeleteUser(@PathVariable long id, @AuthenticationPrincipal Security.Principal actor, jakarta.servlet.http.HttpServletRequest request) {
        return service.deleteUser(id, actor, request);
    }

    @PostMapping("/api/v1/admin/users/{id}/reset-password")
    public ApiResponse<Map<String, String>> resetPassword(@PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return service.resetPassword(service.resolveUser(id), actor);
    }

    @PostMapping("/api/v1/admin/users/{id}/revoke-sessions")
    public ApiResponse<Void> revokeSessions(@PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return service.revokeSessions(service.resolveUser(id), actor);
    }
    @PostMapping("/api/v1/admin/users/all")
    public ApiResponse<PaginationResponse<Map<String, Object>>> searchUsers(@Valid @RequestBody UserFilterRequest filter) {
        return service.searchUsers(filter);
    }
}
