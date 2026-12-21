package com.movie.features.masterdata.dto.response;

import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
public class AssetResponse {
    UUID id;
    String path;
    String project;
    String filename;
    Instant modified;
    long bytes;
    Long smallBytes;
    Integer smallWidth;
    Integer smallHeight;
    Long mediumBytes;
    Integer mediumWidth;
    Integer mediumHeight;
    Long originalBytes;
    Integer originalWidth;
    Integer originalHeight;
}
