package com.movie.features.masterdata.controller;

import com.movie.shared.constant.MediaHttp;
import com.movie.features.masterdata.dto.filter.MediaAssetFilterRequest;
import com.movie.features.masterdata.dto.request.MediaBatchUploadRequest;
import com.movie.features.masterdata.dto.request.MediaUploadRequest;
import com.movie.features.masterdata.dto.response.AssetResponse;
import com.movie.features.masterdata.dto.response.StorageResponse;
import com.movie.features.masterdata.dto.response.UploadResponse;
import com.movie.features.masterdata.service.MediaReferences;
import com.movie.features.masterdata.service.MediaUploads;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @Valid @ModelAttribute MediaUploadRequest request) {
        return uploads.upload(request);
    }

    @PostMapping(value = MediaHttp.UPLOAD_MULTIPLE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(
            @Valid @ModelAttribute MediaBatchUploadRequest request) {
        return uploads.uploadMultiple(request);
    }

    @PostMapping("/all")
    public ResponseEntity<ApiResponse<PaginationResponse<AssetResponse>>> list(
            @Valid @RequestBody MediaAssetFilterRequest filter) {
        return media.forward(
                HttpMethod.POST,
                "/all",
                filter,
                MediaType.APPLICATION_JSON,
                new ParameterizedTypeReference<>() {});
    }

    @GetMapping("/{id:[0-9a-fA-F-]{36}}")
    public ResponseEntity<ApiResponse<AssetResponse>> getById(@PathVariable UUID id) {
        return media.forward(
                HttpMethod.GET, "/" + id, null, null, new ParameterizedTypeReference<>() {});
    }

    @GetMapping("/storage")
    public ResponseEntity<ApiResponse<StorageResponse>> status() {
        return media.forward(
                HttpMethod.GET, "/storage", null, null, new ParameterizedTypeReference<>() {});
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<AssetResponse>> delete(@PathVariable UUID id) {
        return media.forward(
                HttpMethod.DELETE, "/" + id, null, null, new ParameterizedTypeReference<>() {});
    }
}
