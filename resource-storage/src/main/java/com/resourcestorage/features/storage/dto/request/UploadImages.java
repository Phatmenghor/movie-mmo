package com.resourcestorage.features.storage.dto.request;

import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.features.storage.enums.VariantMode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public record UploadImages(@NotNull @Size(min = 1, max = 12) List<@NotNull MultipartFile> files,
                           @NotNull @Pattern(regexp = MediaNames.CATEGORY) String category, VariantMode variants) {}
