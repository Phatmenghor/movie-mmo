package com.movie.features.masterdata.dto.request;

import com.movie.shared.constant.MediaHttp;
import com.movie.shared.enums.VariantMode;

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
