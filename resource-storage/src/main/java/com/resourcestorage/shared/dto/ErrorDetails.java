package com.resourcestorage.shared.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Value;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
@Value
public class ErrorDetails {
    String errorCode;
    Map<String, String> fields;
}
