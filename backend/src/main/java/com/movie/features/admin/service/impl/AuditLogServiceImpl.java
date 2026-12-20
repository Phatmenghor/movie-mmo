package com.movie.features.admin.service.impl;

import com.movie.features.admin.dto.filter.AuditFilterRequest;
import com.movie.features.admin.dto.response.AuditLogResponse;
import com.movie.features.admin.mapper.AuditLogMapper;
import com.movie.features.admin.repository.AuditLogRepository;
import com.movie.features.admin.service.AuditLogService;
import com.movie.features.admin.specification.AuditLogSpecification;
import com.movie.features.auth.repository.AuthSessionRepository;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import com.movie.shared.pagination.PaginationUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Service
public class AuditLogServiceImpl implements AuditLogService {
    private static final Map<String, String> SORT_FIELDS =
            Map.of(
                    "createdAt",
                    "createdAt",
                    "actorEmail",
                    "actorId",
                    "action",
                    "action",
                    "entityType",
                    "entityType");
    private final AuthSessionRepository sessions;
    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final PaginationMapper pagination;
    private final int retentionDays;

    public AuditLogServiceImpl(
            AuthSessionRepository sessions,
            AuditLogRepository repository,
            AuditLogMapper mapper,
            PaginationMapper pagination,
            @Value("${AUDIT_RETENTION_DAYS:90}") int retentionDays) {
        this.sessions = sessions;
        this.repository = repository;
        this.mapper = mapper;
        this.pagination = pagination;
        this.retentionDays = Math.max(1, retentionDays);
    }

    @Override
    public void record(Long actor, String action, String entity, String id) {
        repository.save(mapper.toEntity(actor, action, entity, id));
    }

    @Scheduled(fixedDelay = 3600000)
    public void prune() {
        repository.prune(LocalDateTime.now(ZoneOffset.UTC).minusDays(retentionDays));
        sessions.prune(Instant.now());
    }

    @Override
    public PaginationResponse<AuditLogResponse> search(AuditFilterRequest filter) {
        var page =
                repository.findAll(
                        AuditLogSpecification.filter(filter),
                        PaginationUtils.createPageable(filter, SORT_FIELDS, "createdAt", "id"));
        List<AuditLogResponse> rows = page.getContent().stream().map(mapper::toResponse).toList();
        return pagination.toPaginationResponse(page, rows);
    }
}
