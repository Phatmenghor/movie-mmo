package com.movie.features.admin.service;

import com.movie.features.admin.dto.filter.AuditFilterRequest;
import com.movie.features.admin.dto.response.AuditLogResponse;
import com.movie.global.dto.PaginationResponse;

public interface AuditLogService {
    PaginationResponse<AuditLogResponse> search(AuditFilterRequest filter);

    void record(Long actor, String action, String entity, String id);
}
