package com.movie.features.masterdata.controller;

import com.movie.features.masterdata.dto.filter.MovieFilter;
import com.movie.features.masterdata.dto.request.Movie;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.service.CatalogService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/movies")
@RequiredArgsConstructor
public class AdminMovieController {
    private final CatalogService service;

    @GetMapping("/{id}")
    public ApiResponse<MovieResponse> getMovie(@PathVariable long id) {
        return ApiResponse.success("Movie retrieved successfully", service.getMovie(id));
    }

    @PostMapping("/all")
    public ApiResponse<PaginationResponse<MovieResponse>> search(
            @Valid @RequestBody MovieFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.searchMovies(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MovieResponse> create(@Valid @RequestBody Movie request) {
        return ApiResponse.success("Record created successfully", service.createMovie(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<MovieResponse> update(
            @PathVariable long id, @Valid @RequestBody Movie request) {
        return ApiResponse.success("Record updated successfully", service.updateMovie(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<MovieResponse> delete(@PathVariable long id) {
        return ApiResponse.success("Record deleted successfully", service.deleteMovie(id));
    }
}
