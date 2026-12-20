package com.resourcestorage.features.projectkey.dto.filter;

import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class ProjectFilterRequest {
    @Size(max = 32)
    String search;

    Boolean active;
}
