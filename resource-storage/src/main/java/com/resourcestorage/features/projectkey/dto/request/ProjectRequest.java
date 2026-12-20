package com.resourcestorage.features.projectkey.dto.request;

import com.resourcestorage.shared.constant.MediaNames;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ProjectRequest(@NotBlank @Pattern(regexp = MediaNames.PROJECT_CODE) String code) {}
