package com.movie.features.auth.controller;

import com.movie.features.auth.dto.filter.RoleFilterRequest;
import com.movie.features.auth.dto.request.RoleRequest;
import com.movie.features.auth.dto.response.RoleResponse;
import com.movie.features.auth.service.AdministrationService;
import com.movie.security.Security;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/roles")
@RequiredArgsConstructor
public class AdminRoleController {
    private final AdministrationService service;

    @GetMapping
    public ApiResponse<List<RoleResponse>> list() {
        return ApiResponse.success("Roles retrieved successfully", service.roles());
    }

    @GetMapping("/{id}")
    public ApiResponse<RoleResponse> getRole(@PathVariable UUID id) {
        return ApiResponse.success("Role retrieved successfully", service.getRole(id));
    }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<RoleResponse>> search(
            @Valid @RequestBody RoleFilterRequest filter) {
        return ApiResponse.success("Roles retrieved successfully", service.searchRoles(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RoleResponse> create(
            @Valid @RequestBody RoleRequest body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Role created successfully", service.createRole(body, actor));
    }

    @PutMapping("/{id}")
    public ApiResponse<RoleResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody RoleRequest body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success(
                "Role updated successfully", service.updateRole(id, body, actor));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<RoleResponse> delete(
            @PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Role deleted successfully", service.deleteRole(id, actor));
    }
}
