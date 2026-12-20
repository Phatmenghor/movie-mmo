package com.movie.features.catalog.controller;

import lombok.RequiredArgsConstructor;
import com.movie.features.catalog.dto.request.Ad;
import com.movie.features.catalog.dto.request.AdsSettingsRequest;
import com.movie.features.catalog.dto.response.AdsSettingsResponse;
import com.movie.features.catalog.dto.request.AdFilter;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.service.CatalogService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController

@RequestMapping("/api/v1/admin/ads")
@RequiredArgsConstructor
public class AdminAdController {
    private final CatalogService service;

    @PostMapping("/all")
    @PreAuthorize("hasAuthority('ADVERTISEMENT_VIEW')")
    public ApiResponse<PaginationResponse<AdResponse>> search(@Valid @RequestBody AdFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.searchAds(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADVERTISEMENT_CREATE')")
    @Audited(action = "CREATE", entityType = "ADVERTISEMENT")
    public ApiResponse<AdResponse> create(@Valid @RequestBody Ad request) {
        return ApiResponse.success("Record created successfully", service.createAd(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ADVERTISEMENT_UPDATE')")
    @Audited(action = "UPDATE", entityType = "ADVERTISEMENT", idArgument = 0)
    public ApiResponse<AdResponse> update(@PathVariable long id, @Valid @RequestBody Ad request) {
        return ApiResponse.success("Record updated successfully", service.updateAd(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADVERTISEMENT_DELETE')")
    @Audited(action = "DELETE", entityType = "ADVERTISEMENT", idArgument = 0)
    public ApiResponse<Void> delete(@PathVariable long id) {
        service.deleteAd(id);
        return ApiResponse.success("Record deleted successfully");
    }

    @GetMapping("/settings")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    public ApiResponse<AdsSettingsResponse> settings() {
        return ApiResponse.success("Advertisement settings retrieved successfully", service.settings());
    }

    @PutMapping("/settings")
    @PreAuthorize("hasAuthority('SETTINGS_MANAGE')")
    @Audited(action = "UPDATE", entityType = "SETTINGS")
    public ApiResponse<AdsSettingsResponse> updateSettings(@Valid @RequestBody AdsSettingsRequest request) {
        return ApiResponse.success("Advertisement settings updated successfully", service.updateSettings(request));
    }
}
