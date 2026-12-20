package com.movie.features.admin.controller;

import com.movie.features.admin.dto.AuditDtos.AuditFilterRequest;
import com.movie.features.admin.service.AuditLogService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import com.movie.features.admin.dto.AuditDtos.AuditLogResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@org.springframework.security.access.prepost.PreAuthorize("hasAuthority('AUDIT_LOG_VIEW')")
public class AuditLogController {
    private final AuditLogService service;
    public AuditLogController(AuditLogService service) { this.service = service; }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<AuditLogResponse>> search(@Valid @RequestBody AuditFilterRequest filter) {
        return ApiResponse.success("Audit logs retrieved successfully", service.search(filter));
    }
}
