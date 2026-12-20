package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.features.storage.enums.VariantMode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.multipart.MultipartFile;

public record UploadImage(@NotNull MultipartFile file, @NotNull @Pattern(regexp = MediaNames.CATEGORY) String category,
                          VariantMode variants) {}
