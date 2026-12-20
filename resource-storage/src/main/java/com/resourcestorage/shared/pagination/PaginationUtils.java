package com.resourcestorage.shared.pagination;

import com.resourcestorage.shared.dto.filter.BaseFilterRequest;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

/** One-based API pagination and allow-listed sort fields, as in tool_all. */
public final class PaginationUtils {
    private PaginationUtils() {}

    public static Pageable createPageable(
            BaseFilterRequest filter, Map<String, String> allowed, String defaultField, String id) {
        String requested = filter.getSortBy();
        String field =
                requested == null ? defaultField : allowed.getOrDefault(requested, defaultField);
        var direction =
                "ASC".equalsIgnoreCase(filter.getSortDirection())
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC;
        var sort = field.equals(id) ? Sort.by(direction, field) : Sort.by(direction, field, id);
        return PageRequest.of(
                filter.getPageNo() == null ? 0 : filter.getPageNo() - 1,
                filter.getPageSize() == null ? 15 : filter.getPageSize(),
                sort);
    }
}
