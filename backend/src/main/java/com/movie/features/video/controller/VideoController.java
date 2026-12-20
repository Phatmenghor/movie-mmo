package com.movie.features.video.controller;

import lombok.RequiredArgsConstructor;
import com.movie.features.video.dto.request.ProviderUpdate;
import com.movie.features.video.dto.request.SourceInput;
import com.movie.features.video.dto.request.SourceUpdate;
import com.movie.features.video.dto.request.Validate;
import com.movie.features.video.dto.request.PlaybackEvent;
import com.movie.features.video.dto.response.ProviderResponse;
import com.movie.features.video.dto.response.ProviderHealthResponse;
import com.movie.features.video.dto.response.ProviderTestResponse;
import com.movie.features.video.dto.response.SourceResponse;
import com.movie.features.video.dto.response.ValidationResponse;
import com.movie.features.video.dto.response.SourceVerificationResponse;
import com.movie.features.video.dto.response.PlaybackResponse;
import com.movie.features.video.service.VideoService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController

@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class VideoController {
    private final VideoService service;

    @GetMapping("/admin/providers")
    @PreAuthorize("hasAuthority('VIDEO_PROVIDER_VIEW')")
    public ApiResponse<List<ProviderResponse>> providers() { return ApiResponse.success("Providers retrieved successfully", service.providers()); }

    @GetMapping("/admin/providers/health")
    @PreAuthorize("hasAuthority('VIDEO_PROVIDER_VIEW')")
    public ApiResponse<List<ProviderHealthResponse>> health() { return ApiResponse.success("Provider health retrieved successfully", service.health()); }

    @PutMapping("/admin/providers/{id}")
    @PreAuthorize("hasAuthority('VIDEO_PROVIDER_UPDATE')")
    @Audited(action = "UPDATE", entityType = "VIDEO_PROVIDER", idArgument = 0)
    public ApiResponse<ProviderResponse> updateProvider(@PathVariable long id, @Valid @RequestBody ProviderUpdate update) {
        return ApiResponse.success("Provider updated successfully", service.updateProvider(id, update));
    }

    @PostMapping("/admin/providers/{id}/test")
    @PreAuthorize("hasAuthority('VIDEO_PROVIDER_UPDATE')")
    @Audited(action = "VERIFY", entityType = "VIDEO_PROVIDER", idArgument = 0)
    public ApiResponse<ProviderTestResponse> testProvider(@PathVariable long id) {
        return ApiResponse.success("Provider test completed", service.testProvider(id));
    }

    @PostMapping("/admin/sources/validate")
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_CREATE')")
    public ApiResponse<ValidationResponse> validate(@Valid @RequestBody Validate request) {
        return ApiResponse.success("Source validated successfully", service.validate(request));
    }

    @GetMapping("/admin/movies/{id}/sources")
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_VIEW')")
    public ApiResponse<List<SourceResponse>> adminSources(@PathVariable long id) {
        return ApiResponse.success("Sources retrieved successfully", service.adminSources(id));
    }

    @PostMapping("/admin/movies/{id}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_CREATE')")
    @Audited(action = "CREATE", entityType = "VIDEO_SOURCE")
    public ApiResponse<SourceResponse> addSource(@PathVariable long id, @Valid @RequestBody SourceInput input) {
        return ApiResponse.success("Source created successfully", service.addSource(id, input));
    }

    @PutMapping("/admin/movies/{id}/sources/{sourceId}")
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_UPDATE')")
    @Audited(action = "UPDATE", entityType = "VIDEO_SOURCE", idArgument = 1)
    public ApiResponse<SourceResponse> updateSource(@PathVariable long id, @PathVariable long sourceId, @Valid @RequestBody SourceUpdate input) {
        return ApiResponse.success("Source updated successfully", service.updateSource(id, sourceId, input));
    }

    @PostMapping("/admin/movies/{id}/sources/{sourceId}/verify")
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_UPDATE')")
    @Audited(action = "VERIFY", entityType = "VIDEO_SOURCE", idArgument = 1)
    public ApiResponse<SourceVerificationResponse> verifySource(@PathVariable long id, @PathVariable long sourceId) {
        return ApiResponse.success("Source verification completed", service.verifySource(id, sourceId));
    }

    @DeleteMapping("/admin/movies/{id}/sources/{sourceId}")
    @PreAuthorize("hasAuthority('VIDEO_SOURCE_DELETE')")
    @Audited(action = "DELETE", entityType = "VIDEO_SOURCE", idArgument = 1)
    public ApiResponse<SourceResponse> deleteSource(@PathVariable long id, @PathVariable long sourceId) {
        return ApiResponse.success("Source deleted successfully", service.deleteSource(id, sourceId));
    }

    @GetMapping("/movies/{id}/sources")
    public ApiResponse<PlaybackResponse> publicSources(@PathVariable long id) {
        return ApiResponse.success("Playback sources retrieved successfully", service.publicSources(id));
    }

    @PostMapping("/playback/events")
    public ApiResponse<Void> playbackEvent(@Valid @RequestBody PlaybackEvent event, HttpServletRequest request) {
        service.playbackEvent(event, request.getRemoteAddr());
        return ApiResponse.success("Playback event recorded");
    }
}
