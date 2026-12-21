package com.resourcestorage.features.storage.mapper;

import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.shared.enums.ImageSize;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        imports = ImageSize.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface MediaMapper {
    @Mapping(target = "modified", source = "createdAt")
    AssetResponse toResponse(MediaAsset asset);

    @Mapping(target = "smallUrl", expression = "java(url(asset, ImageSize.SMALL, variants))")
    @Mapping(target = "mediumUrl", expression = "java(url(asset, ImageSize.MEDIUM, variants))")
    @Mapping(
            target = "largeUrl",
            expression = "java(variants ? asset.getPath() + \"?size=large\" : asset.getPath())")
    @Mapping(
            target = "originalUrl",
            expression = "java(variants ? url(asset, ImageSize.ORIGINAL, true) : null)")
    UploadResponse toUpload(MediaAsset asset, boolean variants);

    default String url(MediaAsset asset, ImageSize size, boolean variants) {
        return variants ? asset.getPath() + "?size=" + size.queryValue() : asset.getPath();
    }
}
