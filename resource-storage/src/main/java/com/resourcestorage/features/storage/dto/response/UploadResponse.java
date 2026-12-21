package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import java.util.UUID;

@Value
public class UploadResponse {
    UUID id;
    String path;
    String project;
    String smallUrl;
    String mediumUrl;
    Long smallBytes;
    Integer smallWidth;
    Integer smallHeight;
    Long mediumBytes;
    Integer mediumWidth;
    Integer mediumHeight;
    Long originalBytes;
    Integer originalWidth;
    Integer originalHeight;
    String largeUrl;
    String originalUrl;
}
