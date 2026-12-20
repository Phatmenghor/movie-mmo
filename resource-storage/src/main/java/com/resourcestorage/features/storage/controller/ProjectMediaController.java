package com.resourcestorage.features.storage.controller;

import lombok.RequiredArgsConstructor;
import com.resourcestorage.features.storage.dto.request.AssetFilter;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.features.storage.dto.response.DeletionQueued;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.shared.dto.PaginationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.shared.constant.MediaNames;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/media", "/api/v1/media/{project:" + MediaNames.PROJECT_CODE + "}"})
@RequiredArgsConstructor
public class ProjectMediaController {
    private final MediaService media;
    private final MediaProjectAccess projects;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload one JPEG, PNG or WebP image", security = @SecurityRequirement(name = "projectKey"))
    public ApiResponse<UploadResponse> upload(@PathVariable(required = false) String project, @RequestHeader(value = "X-Project-Key", required = false) String key,
                                               @Valid @ModelAttribute UploadImage body) {
        return ApiResponse.success("Image uploaded successfully", media.upload(projects.authorize(key, project), body.file(), body.category(), body.variants()));
    }

    @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a batch of images", security = @SecurityRequirement(name = "projectKey"))
    public ApiResponse<List<UploadResponse>> uploadMultiple(@PathVariable(required = false) String project,
            @RequestHeader(value = "X-Project-Key", required = false) String key, @Valid @ModelAttribute UploadImages body) {
        return ApiResponse.success("Images uploaded successfully", media.uploadAll(projects.authorize(key, project), body.files(), body.category(), body.variants()));
    }

    @PostMapping("/all")
    @Operation(summary = "List images in one project", security = @SecurityRequirement(name = "projectKey"))
    public ApiResponse<PaginationResponse<AssetResponse>> list(@PathVariable(required = false) String project,
            @RequestHeader(value = "X-Project-Key", required = false) String key, @Valid @RequestBody AssetFilter filter) {
        return ApiResponse.success("Images retrieved successfully", media.mediaAssets(projects.authorize(key, project), filter));
    }

    @DeleteMapping("/{id:[0-9a-fA-F-]{36}}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Queue an unreferenced image for deletion", security = @SecurityRequirement(name = "projectKey"))
    public ApiResponse<Void> delete(@PathVariable(required = false) String project, @PathVariable UUID id,
            @RequestHeader(value = "X-Project-Key", required = false) String key) {
        media.delete(projects.authorize(key, project), id);
        return ApiResponse.success("Image queued for deletion");
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Queue all unreferenced images in one project for deletion", security = @SecurityRequirement(name = "projectKey"))
    public ApiResponse<DeletionQueued> deleteAll(@PathVariable(required = false) String project,
            @RequestHeader(value = "X-Project-Key", required = false) String key) {
        return ApiResponse.success("Images queued for deletion", new DeletionQueued(media.deleteProject(projects.authorize(key, project))));
    }

    @GetMapping("/storage")
    public ApiResponse<StorageResponse> storage(@PathVariable(required = false) String project,
            @RequestHeader(value = "X-Project-Key", required = false) String key) {
        return ApiResponse.success("Storage retrieved successfully", media.storage(projects.authorize(key, project)));
    }

}
