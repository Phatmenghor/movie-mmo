package com.movie.features.admin.dto.request;

import com.movie.shared.dto.BaseFilterRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AuditFilterRequest extends BaseFilterRequest {
    private String action;
    private String entityType;
}
