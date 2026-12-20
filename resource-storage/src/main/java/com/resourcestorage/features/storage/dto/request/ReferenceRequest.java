package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.constant.MediaNames;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReferenceRequest(@NotBlank @Size(max = 2048) String path,
                                   @NotBlank @Pattern(regexp = MediaNames.CATEGORY) String category) {}
