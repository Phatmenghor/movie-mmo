package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.features.storage.enums.VariantMode;
import com.resourcestorage.shared.constant.MediaNames;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

@Value
public class UploadImage {
    @NotNull MultipartFile file;

    @NotNull
    @Pattern(regexp = MediaNames.CATEGORY)
    String category;

    VariantMode variants;
}
