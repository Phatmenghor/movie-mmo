package com.movie.features.media.dto.request;

import com.movie.features.media.constant.MediaHttp;
import com.movie.features.media.enums.VariantMode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

@Value
public class MediaUploadRequest {
    @NotNull MultipartFile file;

    @NotBlank
    @Pattern(regexp = MediaHttp.CATEGORY_PATTERN)
    String category;

    VariantMode variants;
}
