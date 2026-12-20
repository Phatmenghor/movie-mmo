package com.movie.features.catalog.controller;

import lombok.RequiredArgsConstructor;
import com.movie.features.catalog.dto.request.Movie;
import com.movie.features.catalog.dto.request.MovieQuery;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.HomeResponse;
import com.movie.features.catalog.service.CatalogService;
import com.movie.features.catalog.service.PublicCatalogService;
import com.movie.shared.dto.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController

@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PublicCatalog {
    private final PublicCatalogService catalog;
    private final CatalogService mutations;

    @GetMapping("/movies")
    public ApiResponse<List<MovieResponse>> movies(@Valid @ModelAttribute MovieQuery query) {
        return ApiResponse.success("Movies retrieved successfully", catalog.movies(query));
    }

    @GetMapping("/movies/home")
    public ApiResponse<HomeResponse> home() { return ApiResponse.success("Home retrieved successfully", catalog.home()); }

    @GetMapping("/movies/{id}")
    public ApiResponse<MovieResponse> movie(@PathVariable long id) {
        return ApiResponse.success("Movie retrieved successfully", catalog.movie(id));
    }

    @GetMapping("/genres")
    public ApiResponse<List<GenreResponse>> genres() {
        return ApiResponse.success("Genres retrieved successfully", catalog.genres());
    }

    @GetMapping("/ads")
    public ApiResponse<List<AdResponse>> ads() {
        return ApiResponse.success("Advertisements retrieved successfully", catalog.ads());
    }

    @PostMapping("/ads/{id}/{event:impression|click}")
    public ApiResponse<Void> event(@PathVariable long id, @PathVariable String event) {
        mutations.event(id, event);
        return ApiResponse.success("Advertisement event recorded");
    }
}
