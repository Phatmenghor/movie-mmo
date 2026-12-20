package com.resourcestorage.features.storage.model;

import com.resourcestorage.global.domain.BaseUuidEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_assets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaAsset extends BaseUuidEntity {
    private String project;
    private String category;
    private String filename;
    private String path;
    private String contentType;
    private long decodedBytes;
    private String etag;
    private Integer width;
    private Integer height;
    private String storageMonth;

    public MediaAsset(
            UUID id,
            String project,
            String category,
            String filename,
            String path,
            String storageMonth,
            int width,
            int height,
            long decodedBytes,
            String etag,
            Instant createdAt) {
        super(id, createdAt);
        this.project = project;
        this.category = category;
        this.filename = filename;
        this.path = path;
        this.storageMonth = storageMonth;
        this.width = width;
        this.height = height;
        this.decodedBytes = decodedBytes;
        this.etag = etag;
        this.contentType = "image/jpeg";
    }
}
