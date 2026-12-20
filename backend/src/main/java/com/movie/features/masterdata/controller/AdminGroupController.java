package com.movie.features.masterdata.controller;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.request.MovieGroupRequest;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.service.MovieGroupService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/groups")
@RequiredArgsConstructor
public class AdminGroupController {
    private final MovieGroupService service;

    @GetMapping("/{id}")
    public ApiResponse<MovieGroupResponse> get(@PathVariable long id) {
        return ApiResponse.success("Group retrieved successfully", service.get(id));
    }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<MovieGroupResponse>> search(
            @Valid @RequestBody CatalogFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.search(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MovieGroupResponse> create(@Valid @RequestBody MovieGroupRequest request) {
        return ApiResponse.success("Record created successfully", service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<MovieGroupResponse> update(
            @PathVariable long id, @Valid @RequestBody MovieGroupRequest request) {
        return ApiResponse.success("Record updated successfully", service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<MovieGroupResponse> delete(@PathVariable long id) {
        return ApiResponse.success("Record deleted successfully", service.delete(id));
    }
}
