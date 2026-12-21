package com.resourcestorage.features.storage.controller;

import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.ImageQuery;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.DeletedAssets;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.shared.component.ImageDelivery;
import com.resourcestorage.shared.component.ProjectKeyGuard;
import com.resourcestorage.shared.constant.StorageHeaders;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.shared.dto.PaginationResponse;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class MediaController {
    private static final String API_PATH = "/api/v1/media";
    private final MediaService media;
    private final ProjectKeyGuard projectKeys;
    private final ImageDelivery images;

    @SecurityRequirement(name = "projectKey")
    @PostMapping(value = API_PATH + "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<UploadResponse> upload(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @ModelAttribute UploadImage body) {
        return ApiResponse.success(
                "Image uploaded successfully", media.upload(projectKeys.authorize(key), body));
    }

    @SecurityRequirement(name = "projectKey")
    @PostMapping(
            value = API_PATH + "/upload-multiple",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<List<UploadResponse>> uploadMultiple(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @ModelAttribute UploadImages body) {
        return ApiResponse.success(
                "Images uploaded successfully", media.uploadAll(projectKeys.authorize(key), body));
    }

    @SecurityRequirement(name = "projectKey")
    @GetMapping(API_PATH)
    public ApiResponse<PaginationResponse<AssetResponse>> list(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @ModelAttribute AssetFilter filter) {
        return ApiResponse.success(
                "Images retrieved successfully",
                media.mediaAssets(projectKeys.authorize(key), filter));
    }

    @SecurityRequirement(name = "projectKey")
    @GetMapping(API_PATH + "/{id}")
    public ApiResponse<AssetResponse> getById(
            @PathVariable UUID id,
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success(
                "Image retrieved successfully", media.getById(projectKeys.authorize(key), id));
    }

    @SecurityRequirement(name = "projectKey")
    @DeleteMapping(API_PATH + "/{id}")
    public ApiResponse<AssetResponse> delete(
            @PathVariable UUID id,
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success("Image deleted", media.delete(projectKeys.authorize(key), id));
    }

    @SecurityRequirement(name = "projectKey")
    @DeleteMapping(API_PATH)
    public ApiResponse<DeletedAssets> deleteAll(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success(
                "Images deleted", media.deleteProject(projectKeys.authorize(key)));
    }

    @GetMapping("/media/{project}/{month}/{id}")
    public ResponseEntity<Resource> image(
            @PathVariable String project,
            @PathVariable String month,
            @PathVariable UUID id,
            @Valid @ModelAttribute ImageQuery query,
            WebRequest request) {
        return images.deliver(
                new ImageReadRequest(
                        "/media/" + project + "/" + month + "/" + id, query.requestedSize()),
                request);
    }
}
