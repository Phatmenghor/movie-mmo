package com.resourcestorage.features.projectkey.dto.request;

import com.resourcestorage.shared.constant.MediaNames;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import lombok.Value;

@Value
public class ProjectRequest {
    @NotBlank
    @Pattern(regexp = MediaNames.PROJECT_CODE)
    String code;
}
