package com.movie.features.masterdata.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Value
public class MediaBatchUploadRequest {
    @NotNull
    @Size(min = 1, max = 12)
    List<@NotNull MultipartFile> files;
}
