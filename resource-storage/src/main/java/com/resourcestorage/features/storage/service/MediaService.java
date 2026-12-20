package com.resourcestorage.features.storage.service;

import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.DeletedAssets;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.features.storage.dto.response.StoredImageResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.shared.dto.PaginationResponse;

import java.util.List;
import java.util.UUID;

public interface MediaService {
    UploadResponse upload(String project, UploadImage request);

    List<UploadResponse> uploadAll(String project, UploadImages request);

    StoredImageResponse read(ImageReadRequest request);

    AssetResponse delete(String project, UUID id);

    DeletedAssets deleteProject(String project);

    PaginationResponse<AssetResponse> mediaAssets(String project, AssetFilter filter);

    AssetResponse getById(String project, UUID id);

    StorageResponse storage(String project);

    String asset(String project, String value, String category);
}
