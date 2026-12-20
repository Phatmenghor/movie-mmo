package com.movie.features.masterdata.repository;

import com.movie.features.masterdata.dto.filter.MovieFilter;
import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.dto.response.HomeResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.Movie;
import com.movie.features.masterdata.specification.CatalogSpecification;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogRepository {
    private static final Sort LATEST = Sort.by(Sort.Direction.DESC, "catalogId");
    private static final Sort RATING = Sort.by(Sort.Direction.DESC, "rating", "catalogId");
    private final MovieRepository movies;
    private final CatalogMapper mapper;

    public List<MovieResponse> movies(MovieQuery query) {
        Sort sort = "rating".equals(query.getSort()) ? RATING : LATEST;
        return movies.findAll(
                        CatalogSpecification.publicMovies(query),
                        PageRequest.of(query.getPage(), 24, sort))
                .map(mapper::movie)
                .getContent();
    }

    public HomeResponse home(Long category, Long movieType, Long group) {
        var filters = CatalogSpecification.movieAssociations(category, movieType, group);
        return new HomeResponse(
                movieRows(
                        filters.and(CatalogSpecification.homeGroup("Featured")),
                        6,
                        LATEST),
                movieRows(
                        filters.and(CatalogSpecification.homeGroup("Trending")),
                        8,
                        LATEST),
                movieRows(filters, 8, LATEST),
                movieRows(filters, 8, RATING));
    }

    private List<MovieResponse> movieRows(Specification<Movie> filter, int size, Sort sort) {
        return movies.findAll(
                        CatalogSpecification.<Movie>active().and(filter), PageRequest.of(0, size, sort))
                .map(mapper::movie)
                .getContent();
    }

    public MovieResponse findMovie(long id) {
        return movies.findByCatalogIdAndIsDeletedFalse(id)
                .map(mapper::movie)
                .orElseThrow(CatalogRepository::missing);
    }

    public Page<MovieResponse> searchMovies(MovieFilter filter) {
        return movies.findAll(
                        CatalogSpecification.adminMovies(filter), CatalogSpecification.page(filter))
                .map(mapper::movie);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }
}
