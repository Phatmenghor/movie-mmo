package com.resourcestorage.features.storage.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Value
public class UploadImages {
    @NotNull
    @Size(min = 1)
    List<@NotNull MultipartFile> files;
}
