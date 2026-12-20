package com.resourcestorage.features.storage.mapper;

import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.model.MediaAsset;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MediaMapper {
    @Mapping(target = "modified", source = "createdAt")
    @Mapping(target = "bytes", source = "decodedBytes")
    AssetResponse toResponse(MediaAsset asset);

    @Mapping(target = "smallUrl", source = "path")
    @Mapping(target = "largeUrl", source = "path")
    UploadResponse toUpload(MediaAsset asset);
}
