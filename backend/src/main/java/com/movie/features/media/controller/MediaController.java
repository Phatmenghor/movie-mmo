package com.movie.features.media.controller;

import com.movie.features.media.dto.MediaDtos.*;
import com.movie.features.media.service.MediaService;
import com.movie.shared.dto.ApiResponse;
import java.io.IOException;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class MediaController {
    private final MediaService service;

    public MediaController(MediaService service) { this.service = service; }

    @PostMapping("/media/all")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ApiResponse<PaginationResponse<AssetResponse>> mediaAssets(@Valid @RequestBody AssetFilter filter) throws IOException {
        return ApiResponse.success("Media retrieved successfully", service.mediaAssets(filter));
    }

    @GetMapping("/storage")
    @PreAuthorize("hasAuthority('MEDIA_VIEW')")
    public ApiResponse<StorageResponse> storage() throws IOException {
        return ApiResponse.success("Storage retrieved successfully", service.storage());
    }

    @GetMapping("/media/upload-session")
    @PreAuthorize("hasAuthority('MEDIA_CREATE')")
    public ApiResponse<Void> authorizeUpload() { return ApiResponse.success("Upload authorized"); }
}
