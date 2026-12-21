package com.resourcestorage.features.storage.model;

import com.resourcestorage.shared.domain.BaseUUIDEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "media_assets")
public class MediaAsset extends BaseUUIDEntity {
    private String project;
    private String filename;
    private String path;
    private String contentType;

    @Column(name = "decoded_bytes")
    private long bytes;

    private Long smallBytes;
    private Integer smallWidth;
    private Integer smallHeight;
    private Long mediumBytes;
    private Integer mediumWidth;
    private Integer mediumHeight;
    private Long originalBytes;
    private Integer originalWidth;
    private Integer originalHeight;

    @Column(name = "file_key", columnDefinition = "text")
    private String fileKey;
}
