package com.resourcestorage.features.projectkey.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class ProjectKeyRequest {
    @NotBlank
    @Size(max = 120)
    String name;
}
