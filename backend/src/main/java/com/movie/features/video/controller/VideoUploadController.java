package com.movie.features.video.controller;

import com.movie.features.auth.constant.StaffRoles;
import com.movie.features.video.dto.request.UploadRequest;
import com.movie.features.video.dto.response.UploadedVideo;
import com.movie.features.video.service.ProviderUploadService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/movies/{id}/sources/upload")
@RequiredArgsConstructor
public class VideoUploadController {
    private final ProviderUploadService uploads;

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    @Audited(action = "UPLOAD", entityType = "VIDEO_SOURCE")
    public ApiResponse<UploadedVideo> upload(
            @PathVariable long id, @Valid @ModelAttribute UploadRequest request) {
        return ApiResponse.success("Video submitted to the provider", uploads.upload(id, request));
    }
}
