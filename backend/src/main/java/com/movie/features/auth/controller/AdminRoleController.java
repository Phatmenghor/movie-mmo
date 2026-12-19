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
public class AdminRoleController {
    private final AdministrationService service;

    public AdminRoleController(AdministrationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/admin/roles")
    public ApiResponse<List<RoleResponse>> roles() {
        return service.roles();
    }

    @GetMapping("/api/v1/admin/permissions")
    public ApiResponse<List<String>> permissions() {
        return service.permissions();
    }

    @PostMapping("/api/v1/admin/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RoleResponse> createRole(@Valid @RequestBody RoleRequest request, @AuthenticationPrincipal Security.Principal actor) {
        return service.createRole(request, actor);
    }

    @PutMapping("/api/v1/admin/roles/{id}")
    public ApiResponse<RoleResponse> updateRole(@PathVariable UUID id, @Valid @RequestBody RoleRequest request, @AuthenticationPrincipal Security.Principal actor) {
        return service.updateRole(id, request, actor);
    }

    @DeleteMapping("/api/v1/admin/roles/{id}")
    public ApiResponse<Void> deleteRole(@PathVariable UUID id, @AuthenticationPrincipal Security.Principal actor) {
        return service.deleteRole(id, actor);
    }
    @PostMapping("/api/v1/admin/roles/all")
    public ApiResponse<PaginationResponse<RoleResponse>> searchRoles(@Valid @RequestBody RoleFilterRequest filter) {
        return service.searchRoles(filter);
    }
}
