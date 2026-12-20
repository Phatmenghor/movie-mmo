package com.movie.features.masterdata.dto.request;

import com.movie.shared.constant.MediaHttp;
import com.movie.shared.enums.VariantMode;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Value
public class MediaBatchUploadRequest {
    @NotNull
    @Size(min = 1, max = 12)
    List<@NotNull MultipartFile> files;

    @NotBlank
    @Pattern(regexp = MediaHttp.CATEGORY_PATTERN)
    String category;

    VariantMode variants;
}
