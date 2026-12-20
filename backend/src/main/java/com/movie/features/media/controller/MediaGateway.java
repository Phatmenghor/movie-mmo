package com.movie.features.media.controller;

import com.movie.features.auth.constant.StaffRoles;
import com.movie.features.media.constant.MediaHttp;
import com.movie.features.media.dto.filter.MediaAssetFilterRequest;
import com.movie.features.media.dto.request.MediaBatchUploadRequest;
import com.movie.features.media.dto.request.MediaUploadRequest;
import com.movie.features.media.dto.response.AssetResponse;
import com.movie.features.media.dto.response.StorageResponse;
import com.movie.features.media.dto.response.UploadResponse;
import com.movie.features.media.service.MediaReferences;
import com.movie.features.media.service.MediaUploads;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaGateway {
    private final MediaReferences media;
    private final MediaUploads uploads;

    @PostMapping(value = MediaHttp.UPLOAD, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @Valid @ModelAttribute MediaUploadRequest request) {
        return uploads.upload(request);
    }

    @PostMapping(value = MediaHttp.UPLOAD_MULTIPLE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(
            @Valid @ModelAttribute MediaBatchUploadRequest request) {
        return uploads.uploadMultiple(request);
    }

    @PostMapping("/all")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ResponseEntity<ApiResponse<PaginationResponse<AssetResponse>>> list(
            @Valid @RequestBody MediaAssetFilterRequest filter) {
        return media.forward(
                HttpMethod.POST,
                "/all",
                filter,
                MediaType.APPLICATION_JSON,
                new ParameterizedTypeReference<>() {});
    }

    @GetMapping("/storage")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ResponseEntity<ApiResponse<StorageResponse>> status() {
        return media.forward(
                HttpMethod.GET, "/storage", null, null, new ParameterizedTypeReference<>() {});
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ResponseEntity<ApiResponse<AssetResponse>> delete(@PathVariable UUID id) {
        return media.forward(
                HttpMethod.DELETE, "/" + id, null, null, new ParameterizedTypeReference<>() {});
    }
}
