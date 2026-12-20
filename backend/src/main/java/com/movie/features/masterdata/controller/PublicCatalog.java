package com.movie.features.masterdata.controller;

import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.dto.response.HomeResponse;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.dto.response.MovieTypeResponse;
import com.movie.features.masterdata.service.PublicCatalogService;
import com.movie.shared.dto.ApiResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PublicCatalog {
    private final PublicCatalogService catalog;

    @GetMapping("/movies")
    public ApiResponse<List<MovieResponse>> movies(@Valid @ModelAttribute MovieQuery query) {
        return ApiResponse.success("Movies retrieved successfully", catalog.movies(query));
    }

    @GetMapping("/movies/home")
    public ApiResponse<HomeResponse> home(
            @RequestParam(required = false) @Positive Long category,
            @RequestParam(required = false) @Positive Long movieType,
            @RequestParam(required = false) @Positive Long group) {
        return ApiResponse.success(
                "Home retrieved successfully", catalog.home(category, movieType, group));
    }

    @GetMapping("/movies/{id}")
    public ApiResponse<MovieResponse> movie(@PathVariable long id) {
        return ApiResponse.success("Movie retrieved successfully", catalog.movie(id));
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> categories() {
        return ApiResponse.success("Categories retrieved successfully", catalog.categories());
    }

    @GetMapping("/movie-types")
    public ApiResponse<List<MovieTypeResponse>> movieTypes() {
        return ApiResponse.success("Movie types retrieved successfully", catalog.movieTypes());
    }

    @GetMapping("/groups")
    public ApiResponse<List<MovieGroupResponse>> groups() {
        return ApiResponse.success("Groups retrieved successfully", catalog.groups());
    }
}
