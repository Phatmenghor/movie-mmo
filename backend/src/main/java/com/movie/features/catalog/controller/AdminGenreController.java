package com.movie.features.catalog.controller;

import lombok.RequiredArgsConstructor;
import com.movie.features.catalog.dto.request.Genre;
import com.movie.features.catalog.dto.request.CatalogFilter;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.service.CatalogService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController

@RequestMapping("/api/v1/admin/genres")
@RequiredArgsConstructor
public class AdminGenreController {
    private final CatalogService service;

    @PostMapping("/all")
    @PreAuthorize("hasAuthority('GENRE_VIEW')")
    public ApiResponse<PaginationResponse<GenreResponse>> search(@Valid @RequestBody CatalogFilter filter) {
        return ApiResponse.success("Records retrieved successfully", service.searchGenres(filter));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('GENRE_CREATE')")
    @Audited(action = "CREATE", entityType = "GENRE")
    public ApiResponse<GenreResponse> create(@Valid @RequestBody Genre request) {
        return ApiResponse.success("Record created successfully", service.createGenre(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('GENRE_UPDATE')")
    @Audited(action = "UPDATE", entityType = "GENRE", idArgument = 0)
    public ApiResponse<GenreResponse> update(@PathVariable long id, @Valid @RequestBody Genre request) {
        return ApiResponse.success("Record updated successfully", service.updateGenre(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('GENRE_DELETE')")
    @Audited(action = "DELETE", entityType = "GENRE", idArgument = 0)
    public ApiResponse<GenreResponse> delete(@PathVariable long id) {
        return ApiResponse.success("Record deleted successfully", service.deleteGenre(id));
    }
}
