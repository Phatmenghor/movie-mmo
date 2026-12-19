package com.movie.features.admin.service.impl;

import com.movie.features.admin.dto.AuditDtos.AuditFilterRequest;
import com.movie.features.admin.dto.AuditDtos.AuditLogResponse;
import com.movie.features.admin.mapper.AuditLogMapper;
import com.movie.features.admin.repository.AuditLogRepository;
import com.movie.features.admin.service.AuditLogService;
import com.movie.features.admin.specification.AuditLogSpecification;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class AuditLogServiceImpl implements AuditLogService {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "createdAt", "createdAt", "actorEmail", "actorId", "action", "action", "entityType", "entityType");
    private final JdbcTemplate db;
    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final PaginationMapper pagination;
    private final int retentionDays;

    public AuditLogServiceImpl(JdbcTemplate db, AuditLogRepository repository, AuditLogMapper mapper, PaginationMapper pagination,
                               @Value("${AUDIT_RETENTION_DAYS:90}") int retentionDays) {
        this.db = db;
        this.repository = repository;
        this.mapper = mapper;
        this.pagination = pagination;
        this.retentionDays = Math.max(1, retentionDays);
    }

    @Override
    public void record(Long actor, String action, String entity, String id) {
        db.update("INSERT INTO audit_logs(actor_id,action,entity_type,entity_id) VALUES (?,?,?,?)", actor, action, entity, id);
    }

    @Scheduled(fixedDelay = 3600000)
    public void prune() {
        db.update("DELETE FROM audit_logs WHERE created_at < now() - (? * interval '1 day')", retentionDays);
        db.update("DELETE FROM auth_sessions WHERE expires_at <= now()");
    }

    @Override
    public ApiResponse<PaginationResponse<AuditLogResponse>> search(AuditFilterRequest filter) {
        String property = filter.getSortBy() == null ? "createdAt" : SORT_FIELDS.getOrDefault(filter.getSortBy(), "createdAt");
        var direction = "ASC".equalsIgnoreCase(filter.getSortDirection()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        var page = repository.findAll(AuditLogSpecification.filter(filter), PageRequest.of(
                filter.getPageNo() == null ? 0 : filter.getPageNo() - 1,
                filter.getPageSize() == null ? 15 : filter.getPageSize(), Sort.by(direction, property, "id")));
        List<AuditLogResponse> rows = page.getContent().stream().map(mapper::toResponse).toList();
        return ApiResponse.success("Audit logs retrieved successfully", pagination.toPaginationResponse(page, rows));
    }
}
