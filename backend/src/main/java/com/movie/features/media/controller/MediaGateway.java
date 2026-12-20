package com.movie.features.media.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.features.media.dto.response.AssetResponse;
import com.movie.features.media.dto.response.StorageResponse;
import com.movie.features.media.dto.response.UploadResponse;
import com.movie.features.media.service.MediaReferences;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaGateway {
    private final MediaReferences media;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MEDIA_CREATE')")
    public ResponseEntity<ApiResponse<UploadResponse>> upload(@RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String category, @RequestParam(required = false) String variants) {
        return media.forward(HttpMethod.POST, "/upload", multipart("file", List.of(file), category, variants),
                MediaType.MULTIPART_FORM_DATA, new ParameterizedTypeReference<>() {});
    }

    @PostMapping(value = "/upload-multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('MEDIA_CREATE')")
    public ResponseEntity<ApiResponse<List<UploadResponse>>> uploadMultiple(@RequestPart("files") List<MultipartFile> files,
            @RequestParam(required = false) String category, @RequestParam(required = false) String variants) {
        return media.forward(HttpMethod.POST, "/upload-multiple", multipart("files", files, category, variants),
                MediaType.MULTIPART_FORM_DATA, new ParameterizedTypeReference<>() {});
    }

    @PostMapping("/all")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ResponseEntity<ApiResponse<PaginationResponse<AssetResponse>>> list(@RequestBody JsonNode filter) {
        return media.forward(HttpMethod.POST, "/all", filter, MediaType.APPLICATION_JSON, new ParameterizedTypeReference<>() {});
    }

    @GetMapping("/storage")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ResponseEntity<ApiResponse<StorageResponse>> status() {
        return media.forward(HttpMethod.GET, "/storage", null, null, new ParameterizedTypeReference<>() {});
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('MEDIA_DELETE')")
    public ResponseEntity<ApiResponse<AssetResponse>> delete(@PathVariable UUID id) {
        return media.forward(HttpMethod.DELETE, "/" + id, null, null, new ParameterizedTypeReference<>() {});
    }

    private static MultiValueMap<String, HttpEntity<?>> multipart(String part, List<MultipartFile> files, String category, String variants) {
        var body = new MultipartBodyBuilder();
        if (category != null) body.part("category", category);
        if (variants != null) body.part("variants", variants);
        files.forEach(file -> body.part(part, file.getResource()));
        return body.build();
    }
}
