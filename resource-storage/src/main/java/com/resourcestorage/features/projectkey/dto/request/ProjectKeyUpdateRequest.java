package com.resourcestorage.features.projectkey.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class ProjectKeyUpdateRequest {
    @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*", message = "must not be blank")
    @Size(max = 120)
    String name;

    @Pattern(regexp = "(?i)ACTIVE|INACTIVE", message = "must be ACTIVE or INACTIVE")
    String status;

    Boolean regenerateKey;
}
