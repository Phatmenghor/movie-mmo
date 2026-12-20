package com.resourcestorage.features.storage.model;

import com.resourcestorage.shared.domain.BaseUUIDEntity;

import com.resourcestorage.shared.domain.StringTrimEntityListener.PreserveWhitespace;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "media_assets")
@NoArgsConstructor
public class MediaAsset extends BaseUUIDEntity {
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

    @Column(name = "file_key", columnDefinition = "text")
    private String fileKey;

    @PreserveWhitespace
    @Column(name = "base64_data", columnDefinition = "text")
    private String base64Data;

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
