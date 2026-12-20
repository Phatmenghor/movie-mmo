package com.movie.features.video.controller;

import com.movie.features.video.dto.request.PlaybackEvent;
import com.movie.features.video.dto.request.ProviderUpdate;
import com.movie.features.video.dto.request.SourceInput;
import com.movie.features.video.dto.request.SourceUpdate;
import com.movie.features.video.dto.request.Validate;
import com.movie.features.video.dto.response.PlaybackResponse;
import com.movie.features.video.dto.response.ProviderHealthResponse;
import com.movie.features.video.dto.response.ProviderResponse;
import com.movie.features.video.dto.response.ProviderTestResponse;
import com.movie.features.video.dto.response.SourceResponse;
import com.movie.features.video.dto.response.SourceVerificationResponse;
import com.movie.features.video.dto.response.ValidationResponse;
import com.movie.features.video.service.VideoService;
import com.movie.shared.dto.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class VideoController {
    private final VideoService service;

    @GetMapping("/admin/providers")
    public ApiResponse<List<ProviderResponse>> providers() {
        return ApiResponse.success("Providers retrieved successfully", service.providers());
    }

    @GetMapping("/admin/providers/{id}")
    public ApiResponse<ProviderResponse> getProvider(@PathVariable long id) {
        return ApiResponse.success("Provider retrieved successfully", service.getProvider(id));
    }

    @GetMapping("/admin/providers/health")
    public ApiResponse<List<ProviderHealthResponse>> health() {
        return ApiResponse.success("Provider health retrieved successfully", service.health());
    }

    @PutMapping("/admin/providers/{id}")
    public ApiResponse<ProviderResponse> updateProvider(
            @PathVariable long id, @Valid @RequestBody ProviderUpdate update) {
        return ApiResponse.success(
                "Provider updated successfully", service.updateProvider(id, update));
    }

    @PostMapping("/admin/providers/{id}/test")
    public ApiResponse<ProviderTestResponse> testProvider(@PathVariable long id) {
        return ApiResponse.success("Provider test completed", service.testProvider(id));
    }

    @PostMapping("/admin/sources/validate")
    public ApiResponse<ValidationResponse> validate(@Valid @RequestBody Validate request) {
        return ApiResponse.success("Source validated successfully", service.validate(request));
    }

    @GetMapping("/admin/movies/{id}/sources")
    public ApiResponse<List<SourceResponse>> adminSources(@PathVariable long id) {
        return ApiResponse.success("Sources retrieved successfully", service.adminSources(id));
    }

    @PostMapping("/admin/movies/{id}/sources")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SourceResponse> addSource(
            @PathVariable long id, @Valid @RequestBody SourceInput input) {
        return ApiResponse.success("Source created successfully", service.addSource(id, input));
    }

    @PutMapping("/admin/movies/{id}/sources/{sourceId}")
    public ApiResponse<SourceResponse> updateSource(
            @PathVariable long id,
            @PathVariable long sourceId,
            @Valid @RequestBody SourceUpdate input) {
        return ApiResponse.success(
                "Source updated successfully", service.updateSource(id, sourceId, input));
    }

    @PostMapping("/admin/movies/{id}/sources/{sourceId}/verify")
    public ApiResponse<SourceVerificationResponse> verifySource(
            @PathVariable long id, @PathVariable long sourceId) {
        return ApiResponse.success(
                "Source verification completed", service.verifySource(id, sourceId));
    }

    @DeleteMapping("/admin/movies/{id}/sources/{sourceId}")
    public ApiResponse<SourceResponse> deleteSource(
            @PathVariable long id, @PathVariable long sourceId) {
        return ApiResponse.success(
                "Source deleted successfully", service.deleteSource(id, sourceId));
    }

    @GetMapping("/movies/{id}/sources")
    public ApiResponse<PlaybackResponse> publicSources(@PathVariable long id) {
        return ApiResponse.success(
                "Playback sources retrieved successfully", service.publicSources(id));
    }

    @PostMapping("/playback/events")
    public ApiResponse<Void> playbackEvent(
            @Valid @RequestBody PlaybackEvent event, HttpServletRequest request) {
        service.playbackEvent(event, request.getRemoteAddr());
        return ApiResponse.success("Playback event recorded");
    }
}
