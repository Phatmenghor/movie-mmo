package com.resourcestorage.features.storage.service;

import com.resourcestorage.features.storage.dto.request.AssetFilter;
import com.resourcestorage.features.storage.enums.Variant;
import com.resourcestorage.features.storage.enums.VariantMode;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.DeletionQueued;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.shared.dto.PaginationResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface MediaService {
    record Image(String contentType, long length, String etag, Resource resource) {}
    UploadResponse upload(String project, MultipartFile file, String category, VariantMode mode);
    List<UploadResponse> uploadAll(String project, List<MultipartFile> files, String category, VariantMode mode);
    Image read(String path, Variant variant);
    AssetResponse delete(String project, UUID id);
    DeletionQueued deleteProject(String project);
    PaginationResponse<AssetResponse> mediaAssets(String project, AssetFilter filter);
    StorageResponse storage(String project);
    String asset(String project, String value, String category);
}
