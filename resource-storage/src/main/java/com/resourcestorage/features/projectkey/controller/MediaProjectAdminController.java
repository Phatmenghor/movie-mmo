package com.resourcestorage.features.projectkey.controller;

import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.projectkey.dto.response.Project;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.features.projectkey.dto.request.ProjectRequest;
import com.resourcestorage.features.projectkey.service.ProjectRetirementService;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/media/projects")
@SecurityRequirement(name = "storageAdminKey")
public class MediaProjectAdminController {
    private final MediaProjectAccess projects;
    private final ProjectRetirementService retirement;

    @GetMapping
    public ApiResponse<List<Project>> list() { return ApiResponse.success("Projects retrieved", projects.projects()); }

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectKey>> create(@Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("Project created", projects.create(request.code())));
    }

    @PostMapping("/{project}/key")
    public ResponseEntity<ApiResponse<ProjectKey>> rotate(@PathVariable String project) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success("Project key rotated", projects.rotate(project)));
    }

    @DeleteMapping("/{project}/key")
    public ApiResponse<Void> revoke(@PathVariable String project) {
        projects.revoke(project);
        return ApiResponse.success("Project key revoked");
    }

    @DeleteMapping("/{project}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Void> remove(@PathVariable String project) {
        retirement.retire(project);
        return ApiResponse.success("Project deletion queued");
    }
}
