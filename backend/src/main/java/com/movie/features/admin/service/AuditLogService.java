package com.movie.features.admin.service;

import com.movie.features.admin.dto.AuditDtos.AuditFilterRequest;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import com.movie.features.admin.dto.AuditDtos.AuditLogResponse;

public interface AuditLogService {
    ApiResponse<PaginationResponse<AuditLogResponse>> search(AuditFilterRequest filter);
    void record(Long actor, String action, String entity, String id);
}
