package com.resourcestorage.features.projectkey.dto.filter;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class ProjectKeyFilterRequest {
    @Size(max = 32)
    String search;

    @Pattern(regexp = "(?i)ACTIVE|INACTIVE", message = "must be ACTIVE or INACTIVE")
    String status;
}
