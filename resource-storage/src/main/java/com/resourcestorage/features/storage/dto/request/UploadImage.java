package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.enums.VariantMode;

import jakarta.validation.constraints.NotNull;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

@Value
public class UploadImage {
    @NotNull MultipartFile file;

    VariantMode variants;
}
