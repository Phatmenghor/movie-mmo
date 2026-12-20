package com.movie.features.masterdata.controller;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.request.CategoryRequest;
import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.service.CategoryService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {
    private final CategoryService service;

    @GetMapping("/{id}")
    public ApiResponse<CategoryResponse> get(@PathVariable long id) {
        return ApiResponse.success("Category retrieved successfully", service.get(id));
    }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<CategoryResponse>> search(
            @Valid @RequestBody CatalogFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.search(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("Record created successfully", service.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CategoryResponse> update(
            @PathVariable long id, @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("Record updated successfully", service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<CategoryResponse> delete(@PathVariable long id) {
        return ApiResponse.success("Record deleted successfully", service.delete(id));
    }
}
