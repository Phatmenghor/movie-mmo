package com.movie.features.auth.controller;

import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.dto.ApiResponse;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/permissions")
@PreAuthorize("hasAuthority('PERMISSION_MANAGE')")
public class AdminPermissionController {
    private final AdministrationService service;

    public AdminPermissionController(AdministrationService service) { this.service = service; }

    @GetMapping
    public ApiResponse<List<String>> list() {
        return ApiResponse.success("Permissions retrieved successfully", service.permissions());
    }
}
