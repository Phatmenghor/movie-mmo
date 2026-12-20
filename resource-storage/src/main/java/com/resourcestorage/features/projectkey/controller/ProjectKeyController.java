package com.resourcestorage.features.projectkey.controller;

import com.resourcestorage.features.projectkey.dto.filter.ProjectKeyFilterRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyUpdateRequest;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.features.projectkey.service.ProjectKeyService;
import com.resourcestorage.shared.dto.ApiResponse;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/media/projects")
@SecurityRequirement(name = "storageAdminKey")
public class ProjectKeyController {

    private final ProjectKeyService projects;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProjectKey>>> list(
            @Valid @ModelAttribute ProjectKeyFilterRequest filter) {
        var result = projects.list(filter);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Projects retrieved", result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectKey>> getById(@PathVariable UUID id) {
        var project = projects.getById(id);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project retrieved", project));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectKey>> create(
            @Valid @RequestBody ProjectKeyRequest request) {
        var project = projects.create(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project created", project));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectKey>> update(
            @PathVariable UUID id, @Valid @RequestBody ProjectKeyUpdateRequest request) {
        var project = projects.update(id, request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project updated", project));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<ProjectKey> remove(@PathVariable UUID id) {
        var project = projects.delete(id);

        return ApiResponse.success("Project deleted", project);
    }
}
