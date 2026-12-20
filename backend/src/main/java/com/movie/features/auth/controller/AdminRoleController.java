package com.movie.features.auth.controller;

import com.movie.features.auth.constant.StaffRoles;
import com.movie.features.auth.dto.filter.RoleFilterRequest;
import com.movie.features.auth.dto.request.RoleRequest;
import com.movie.features.auth.dto.response.RoleResponse;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.security.Security;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/roles")
@PreAuthorize(StaffRoles.ADMIN_ONLY)
@RequiredArgsConstructor
public class AdminRoleController {
    private final AdministrationService service;

    @GetMapping
    public ApiResponse<List<RoleResponse>> list() {
        return ApiResponse.success("Roles retrieved successfully", service.roles());
    }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<RoleResponse>> search(
            @Valid @RequestBody RoleFilterRequest filter) {
        return ApiResponse.success("Roles retrieved successfully", service.searchRoles(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Audited(action = "CREATE", entityType = "ROLE")
    public ApiResponse<RoleResponse> create(
            @Valid @RequestBody RoleRequest body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Role created successfully", service.createRole(body, actor));
    }

    @PutMapping("/{id}")
    @Audited(action = "UPDATE", entityType = "ROLE", idArgument = 0)
    public ApiResponse<RoleResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody RoleRequest body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success(
                "Role updated successfully", service.updateRole(id, body, actor));
    }

    @DeleteMapping("/{id}")
    @Audited(action = "DELETE", entityType = "ROLE", idArgument = 0)
    public ApiResponse<RoleResponse> delete(
            @PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Role deleted successfully", service.deleteRole(id, actor));
    }
}
