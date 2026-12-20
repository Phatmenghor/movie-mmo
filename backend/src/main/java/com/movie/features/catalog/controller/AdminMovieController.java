package com.movie.features.catalog.controller;

import com.movie.features.auth.constant.StaffRoles;
import com.movie.features.catalog.dto.filter.MovieFilter;
import com.movie.features.catalog.dto.request.Movie;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.service.CatalogService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/movies")
@RequiredArgsConstructor
public class AdminMovieController {
    private final CatalogService service;

    @PostMapping("/all")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    public ApiResponse<PaginationResponse<MovieResponse>> search(
            @Valid @RequestBody MovieFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.searchMovies(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    @Audited(action = "CREATE", entityType = "MOVIE")
    public ApiResponse<MovieResponse> create(@Valid @RequestBody Movie request) {
        return ApiResponse.success("Record created successfully", service.createMovie(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    @Audited(action = "UPDATE", entityType = "MOVIE", idArgument = 0)
    public ApiResponse<MovieResponse> update(
            @PathVariable long id, @Valid @RequestBody Movie request) {
        return ApiResponse.success("Record updated successfully", service.updateMovie(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(StaffRoles.STAFF_ONLY)
    @Audited(action = "DELETE", entityType = "MOVIE", idArgument = 0)
    public ApiResponse<MovieResponse> delete(@PathVariable long id) {
        return ApiResponse.success("Record deleted successfully", service.deleteMovie(id));
    }
}
