package com.resourcestorage.features.storage.controller;

import lombok.RequiredArgsConstructor;
import com.resourcestorage.features.storage.dto.request.ReferenceRequest;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.shared.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping({"/api/v1/media/references", "/api/v1/media/{project}/references"})
@RequiredArgsConstructor
public class InternalMediaController {
    private final MediaService media;
    private final com.resourcestorage.features.projectkey.service.MediaProjectAccess projects;

    @PostMapping
    public ApiResponse<String> validate(@PathVariable(required = false) String project,
                                        @RequestHeader(value = "X-Project-Key", defaultValue = "") String supplied,
                                        @Valid @RequestBody ReferenceRequest request) {
        return ApiResponse.success("Image reference validated",
                media.asset(projects.authorize(supplied, project), request.path(), request.category()));
    }
}
