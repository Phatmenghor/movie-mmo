package com.resourcestorage.features.storage.model;

import com.resourcestorage.shared.domain.BaseUUIDEntity;
import com.resourcestorage.shared.domain.StringTrimEntityListener.PreserveWhitespace;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "media_asset_data")
@AttributeOverride(
        name = "id",
        column = @Column(name = "asset_id", nullable = false, updatable = false))
public class MediaAssetData extends BaseUUIDEntity {
    @PreserveWhitespace
    @Column(name = "base64_data", columnDefinition = "text")
    private String base64Data;

    @Column(name = "small_file_key", columnDefinition = "text")
    private String smallFileKey;

    @PreserveWhitespace
    @Column(name = "small_base64_data", columnDefinition = "text")
    private String smallBase64Data;

    @Column(name = "original_file_key", columnDefinition = "text")
    private String originalFileKey;

    @PreserveWhitespace
    @Column(name = "original_base64_data", columnDefinition = "text")
    private String originalBase64Data;

    @Column(name = "original_content_type")
    private String originalContentType;
}
