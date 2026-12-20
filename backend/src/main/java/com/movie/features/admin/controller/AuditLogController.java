package com.movie.features.admin.controller;

import lombok.RequiredArgsConstructor;
import com.movie.features.admin.dto.request.AuditFilterRequest;
import com.movie.features.admin.service.AuditLogService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import com.movie.features.admin.dto.response.AuditLogResponse;
import org.springframework.web.bind.annotation.*;

@RestController

@RequestMapping("/api/v1/admin/audit-logs")
@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('AUDIT_LOG_VIEW')")
@RequiredArgsConstructor
public class AuditLogController {
    private final AuditLogService service;

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<AuditLogResponse>> search(@Valid @RequestBody AuditFilterRequest filter) {
        return ApiResponse.success("Audit logs retrieved successfully", service.search(filter));
    }
}
