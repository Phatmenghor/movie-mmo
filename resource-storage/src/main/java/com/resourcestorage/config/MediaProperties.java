package com.resourcestorage.config;

import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.shared.enums.StorageMode;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import lombok.ToString;
import lombok.Value;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;

@Validated
@ConfigurationProperties("app.media")
@Value
public class MediaProperties {
    @Pattern(regexp = MediaNames.PROJECT_CODE)
    String project;

    @ToString.Exclude
    String bootstrapProjectKey;

    @NotNull StorageMode storage;
    @NotNull Path root;

    @Min(1)
    @Max(32)
    int maxUploadMb;

    @Min(1)
    @Max(12)
    int maxBatch;

    @Min(1)
    @Max(50_000_000)
    long maxPixels;

    public StorageMode getStorageMode() {
        return storage == StorageMode.FILE ? StorageMode.FILESYSTEM : storage;
    }
}
