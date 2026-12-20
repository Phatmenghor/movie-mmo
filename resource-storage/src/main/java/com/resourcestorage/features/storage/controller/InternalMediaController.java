package com.resourcestorage.features.storage.controller;

import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.storage.dto.request.ReferenceRequest;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.global.constant.StorageHeaders;
import com.resourcestorage.global.dto.ApiResponse;

import io.swagger.v3.oas.annotations.Hidden;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/api/v1/media/references")
@RequiredArgsConstructor
public class InternalMediaController {
    private final MediaService media;
    private final MediaProjectAccess projects;

    @PostMapping
    public ApiResponse<String> validate(
            @RequestHeader(value = StorageHeaders.PROJECT_KEY, required = false) String key,
            @Valid @RequestBody ReferenceRequest request) {
        return ApiResponse.success(
                "Image reference validated",
                media.asset(projects.authorize(key), request.getPath(), request.getCategory()));
    }
}
