package com.movie.features.admin.dto.filter;

import com.movie.global.dto.filter.BaseFilterRequest;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AuditFilterRequest extends BaseFilterRequest {
    private String action;
    private String entityType;
}
