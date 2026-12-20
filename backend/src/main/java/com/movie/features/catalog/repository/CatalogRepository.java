package com.movie.features.catalog.repository;

import com.movie.features.catalog.dto.filter.AdFilter;
import com.movie.features.catalog.dto.filter.CatalogFilter;
import com.movie.features.catalog.dto.filter.MovieFilter;
import com.movie.features.catalog.dto.filter.MovieQuery;
import com.movie.features.catalog.dto.request.*;
import com.movie.features.catalog.dto.response.*;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.features.catalog.models.Movie;
import com.movie.features.catalog.specification.CatalogSpecification;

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
    private static final Sort LATEST = Sort.by(Sort.Direction.DESC, "id");
    private static final Sort RATING = Sort.by(Sort.Direction.DESC, "rating", "id");
    private final MovieRepository movies;
    private final GenreRepository genres;
    private final AdRepository ads;
    private final CatalogSettingRepository settings;
    private final CatalogMapper mapper;

    public List<MovieResponse> movies(MovieQuery query) {
        Sort sort =
                switch (query.getSort()) {
                    case "rating" -> RATING;
                    case "trending" -> Sort.by(Sort.Direction.DESC, "trending", "id");
                    default -> LATEST;
                };
        return movies.findAll(
                        CatalogSpecification.publicMovies(query),
                        PageRequest.of(query.getPage(), 24, sort))
                .map(mapper::movie)
                .getContent();
    }

    public HomeResponse home() {
        return new HomeResponse(
                movieRows((root, query, cb) -> cb.isTrue(root.get("featured")), 6, LATEST),
                movieRows((root, query, cb) -> cb.isTrue(root.get("trending")), 8, LATEST),
                movieRows(Specification.unrestricted(), 8, LATEST),
                movieRows(Specification.unrestricted(), 8, RATING));
    }

    private List<MovieResponse> movieRows(Specification<Movie> filter, int size, Sort sort) {
        return movies.findAll(
                        CatalogSpecification.published().and(filter), PageRequest.of(0, size, sort))
                .map(mapper::movie)
                .getContent();
    }

    public MovieResponse movie(long id) {
        return movies.findById(id)
                .filter(Movie::isPublished)
                .map(mapper::movie)
                .orElseThrow(CatalogRepository::missing);
    }

    public MovieResponse adminMovie(long id) {
        return movies.findById(id).map(mapper::movie).orElseThrow(CatalogRepository::missing);
    }

    public List<GenreResponse> genres() {
        return genres.findAllByOrderByNameAsc().stream().map(mapper::genre).toList();
    }

    public List<AdResponse> ads() {
        return settings.findById("ads.enabled")
                .filter(value -> "true".equals(value.getValue()))
                .map(value -> ads.findByEnabledTrueOrderByIdAsc().stream().map(mapper::ad).toList())
                .orElseGet(List::of);
    }

    public Page<MovieResponse> searchMovies(MovieFilter filter) {
        return movies.findAll(CatalogSpecification.adminMovies(filter), page(filter))
                .map(mapper::movie);
    }

    public Page<GenreResponse> searchGenres(CatalogFilter filter) {
        return genres.findAll(CatalogSpecification.adminGenres(filter), page(filter))
                .map(mapper::genre);
    }

    public Page<AdResponse> searchAds(AdFilter filter) {
        return ads.findAll(CatalogSpecification.adminAds(filter), page(filter)).map(mapper::ad);
    }

    private static PageRequest page(CatalogFilter filter) {
        return PageRequest.of(
                filter.getPageNo() == null ? 0 : filter.getPageNo() - 1,
                filter.getPageSize() == null ? 15 : filter.getPageSize());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }
}
