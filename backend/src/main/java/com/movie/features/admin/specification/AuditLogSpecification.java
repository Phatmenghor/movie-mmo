package com.movie.features.admin.specification;

import com.movie.features.admin.dto.filter.AuditFilterRequest;
import com.movie.features.admin.models.AuditLog;
import com.movie.shared.specification.BaseSpecification;

import org.springframework.data.jpa.domain.Specification;

public final class AuditLogSpecification extends BaseSpecification {
    private AuditLogSpecification() {}

    public static Specification<AuditLog> filter(AuditFilterRequest request) {
        return BaseSpecification.<AuditLog>active()
                .and(codeIfPresent("action", request.getAction()))
                .and(codeIfPresent("entityType", request.getEntityType()))
                .and(search(request.getSearch(), "actorId", "action", "entityType", "entityId"));
    }
}
