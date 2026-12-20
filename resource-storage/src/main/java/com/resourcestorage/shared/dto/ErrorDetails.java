package com.resourcestorage.shared.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorDetails(String errorCode, Map<String, String> fields) {
    public ErrorDetails(String errorCode) { this(errorCode, Map.of()); }
}
