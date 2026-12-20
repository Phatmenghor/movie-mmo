package com.resourcestorage.features.projectkey.controller;

import com.resourcestorage.features.projectkey.dto.filter.ProjectFilterRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectRequest;
import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.projectkey.service.ProjectRetirementService;
import com.resourcestorage.global.dto.ApiResponse;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/media/projects")
@SecurityRequirement(name = "storageAdminKey")
public class MediaProjectAdminController {
    private final MediaProjectAccess projects;
    private final ProjectRetirementService retirement;

    @GetMapping
    public ApiResponse<List<Project>> list(@Valid @ModelAttribute ProjectFilterRequest filter) {
        return ApiResponse.success("Projects retrieved", projects.projects(filter));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectKey>> create(
            @Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project created", projects.create(request.getCode())));
    }

    @PostMapping("/{project}/key")
    public ResponseEntity<ApiResponse<ProjectKey>> rotate(@PathVariable String project) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project key rotated", projects.rotate(project)));
    }

    @DeleteMapping("/{project}/key")
    public ApiResponse<Project> revoke(@PathVariable String project) {
        return ApiResponse.success("Project key revoked", projects.revoke(project));
    }

    @DeleteMapping("/{project}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Project> remove(@PathVariable String project) {
        return ApiResponse.success("Project deletion queued", retirement.retire(project));
    }
}
