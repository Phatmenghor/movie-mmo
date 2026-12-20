package com.resourcestorage.features.storage.controller;

import com.resourcestorage.shared.constant.StorageHeaders;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.DeletionQueued;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.shared.dto.PaginationResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
@SecurityRequirement(name = "projectKey")
@RequiredArgsConstructor
public class ProjectMediaController {
    private final MediaService media;
    private final MediaProjectAccess projects;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload one JPEG, PNG or WebP image")
    public ApiResponse<UploadResponse> upload(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @ModelAttribute UploadImage body) {
        return ApiResponse.success(
                "Image uploaded successfully",
                media.upload(projects.authorize(key), body));
    }

    @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a batch of images")
    public ApiResponse<List<UploadResponse>> uploadMultiple(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @ModelAttribute UploadImages body) {
        return ApiResponse.success(
                "Images uploaded successfully",
                media.uploadAll(projects.authorize(key), body));
    }

    @PostMapping("/all")
    @Operation(summary = "List images in one project")
    public ApiResponse<PaginationResponse<AssetResponse>> list(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @RequestBody AssetFilter filter) {
        return ApiResponse.success(
                "Images retrieved successfully",
                media.mediaAssets(projects.authorize(key), filter));
    }

    @DeleteMapping("/{id:[0-9a-fA-F-]{36}}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Queue an unreferenced image for deletion")
    public ApiResponse<AssetResponse> delete(
            @PathVariable UUID id,
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success(
                "Image queued for deletion", media.delete(projects.authorize(key), id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Queue all unreferenced images in one project for deletion")
    public ApiResponse<DeletionQueued> deleteAll(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success(
                "Images queued for deletion", media.deleteProject(projects.authorize(key)));
    }

    @GetMapping("/storage")
    public ApiResponse<StorageResponse> storage(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key) {
        return ApiResponse.success(
                "Storage retrieved successfully", media.storage(projects.authorize(key)));
    }
}
