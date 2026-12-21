package com.movie.features.masterdata.dto.request;

import com.movie.shared.enums.VariantMode;

import jakarta.validation.constraints.NotNull;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

@Value
public class MediaUploadRequest {
    @NotNull MultipartFile file;

    VariantMode variants;
}
