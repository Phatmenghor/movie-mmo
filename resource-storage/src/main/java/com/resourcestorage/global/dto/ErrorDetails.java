package com.resourcestorage.global.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Value
@AllArgsConstructor
public class ErrorDetails {
    String errorCode;
    Map<String, String> fields;

    public ErrorDetails(String errorCode) {
        this(errorCode, Map.of());
    }
}
