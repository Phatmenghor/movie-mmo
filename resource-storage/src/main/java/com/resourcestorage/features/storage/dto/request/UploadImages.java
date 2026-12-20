package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.features.storage.enums.VariantMode;
import com.resourcestorage.shared.constant.MediaNames;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Value
public class UploadImages {
    @NotNull
    @Size(min = 1)
    List<@NotNull MultipartFile> files;

    @NotNull
    @Pattern(regexp = MediaNames.CATEGORY)
    String category;

    VariantMode variants;
}
