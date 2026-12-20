package com.movie.features.media.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

@Value
public class MediaUploadRequest {
    @NotNull MultipartFile file;

    @NotBlank
    @Pattern(regexp = MediaAssetFilterRequest.CATEGORY)
    String category;

    @Pattern(regexp = "SMALL|BOTH")
    String variants;
}
