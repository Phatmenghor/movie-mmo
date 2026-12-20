package com.movie.features.masterdata.service.impl;

import com.movie.features.masterdata.dto.filter.MovieFilter;
import com.movie.features.masterdata.dto.request.Movie;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.Category;
import com.movie.features.masterdata.models.MovieGroup;
import com.movie.features.masterdata.models.MovieType;
import com.movie.features.masterdata.repository.CatalogRepository;
import com.movie.features.masterdata.repository.CategoryRepository;
import com.movie.features.masterdata.repository.MovieGroupRepository;
import com.movie.features.masterdata.repository.MovieRepository;
import com.movie.features.masterdata.repository.MovieTypeRepository;
import com.movie.features.masterdata.service.CatalogService;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {
    private final MovieRepository movies;
    private final CategoryRepository categories;
    private final MovieTypeRepository movieTypes;
    private final MovieGroupRepository groups;
    private final CatalogRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;

    @Override
    public PaginationResponse<MovieResponse> searchMovies(MovieFilter filter) {
        return pagination.toPaginationResponse(repository.searchMovies(filter));
    }

    @Override
    public MovieResponse getMovie(long id) {
        return repository.findMovie(id);
    }

    @Transactional
    @Override
    public MovieResponse createMovie(Movie movie) {
        return mapper.movie(saveMovie(null, movie));
    }

    @Transactional
    @Override
    public MovieResponse updateMovie(long id, Movie movie) {
        return mapper.movie(saveMovie(id, movie));
    }

    private com.movie.features.masterdata.models.Movie saveMovie(Long id, Movie request) {
        var record =
                id == null
                        ? new com.movie.features.masterdata.models.Movie()
                        : movies.findByCatalogIdAndIsDeletedFalse(id)
                                .orElseThrow(CatalogServiceImpl::missing);
        validateRating(request);
        mapper.updateMovie(
                request,
                required(request.getTitle(), 200),
                resolveCategory(request.getCategory_id(), record.getCategory()),
                resolveMovieType(request.getMovie_type_id(), record.getMovieType()),
                resolveGroup(request.getGroup_id(), record.getGroup()),
                record);
        return movies.saveAndFlush(record);
    }

    private void validateRating(Movie request) {
        if (request.getRating() == null
                || request.getRating().compareTo(BigDecimal.ZERO) < 0
                || request.getRating().compareTo(BigDecimal.TEN) > 0)
            throw bad("Rating must be between 0 and 10");
    }

    private Category resolveCategory(Long id, Category current) {
        if (id == null) return null;
        if (current != null && id.equals(current.getCatalogId())) return current;
        return categories
                .findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(() -> bad("Category does not exist"));
    }

    private MovieType resolveMovieType(Long id, MovieType current) {
        if (id == null) return null;
        if (current != null && id.equals(current.getCatalogId())) return current;
        return movieTypes
                .findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(() -> bad("Movie type does not exist"));
    }

    private MovieGroup resolveGroup(Long id, MovieGroup current) {
        if (id == null) return null;
        if (current != null && id.equals(current.getCatalogId())) return current;
        return groups.findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(() -> bad("Group does not exist"));
    }

    @Transactional
    @Override
    public MovieResponse deleteMovie(long id) {
        var movie =
                movies.findByCatalogIdAndIsDeletedFalse(id)
                        .orElseThrow(CatalogServiceImpl::missing);
        movie.softDelete();
        return mapper.movie(movie);
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String required(String value, int max) {
        value = optional(value);
        if (value == null || value.length() > max)
            throw bad("Required text exceeds its allowed length or is missing");
        return value;
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
