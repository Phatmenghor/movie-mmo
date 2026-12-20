package com.movie.features.catalog.repository;

import com.movie.features.catalog.dto.request.*;
import com.movie.features.catalog.dto.response.*;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.features.catalog.models.Ad;
import com.movie.features.catalog.models.Genre;
import com.movie.features.catalog.models.Movie;
import com.movie.features.catalog.specification.CatalogSpecification;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
        Sort sort = switch (query.sort()) {
            case "rating" -> RATING;
            case "trending" -> Sort.by(Sort.Direction.DESC, "trending", "id");
            default -> LATEST;
        };
        var published = published().and(CatalogSpecification.search(query.q(), "title"));
        if (query.genre() != null) published = published.and((root, criteria, cb) -> cb.equal(root.get("genre").get("id"), query.genre()));
        return movies.findAll(published, PageRequest.of(query.page(), 24, sort)).map(mapper::movie).getContent();
    }

    public HomeResponse home() {
        return new HomeResponse(
                movieRows((root, query, cb) -> cb.isTrue(root.get("featured")), 6, LATEST),
                movieRows((root, query, cb) -> cb.isTrue(root.get("trending")), 8, LATEST),
                movieRows(Specification.unrestricted(), 8, LATEST),
                movieRows(Specification.unrestricted(), 8, RATING));
    }

    private List<MovieResponse> movieRows(Specification<Movie> filter, int size, Sort sort) {
        return movies.findAll(published().and(filter), PageRequest.of(0, size, sort)).map(mapper::movie).getContent();
    }

    private static Specification<Movie> published() {
        return (root, query, cb) -> cb.isTrue(root.get("published"));
    }

    public MovieResponse movie(long id) {
        return movies.findById(id).filter(Movie::isPublished).map(mapper::movie).orElseThrow(CatalogRepository::missing);
    }

    public MovieResponse adminMovie(long id) {
        return movies.findById(id).map(mapper::movie).orElseThrow(CatalogRepository::missing);
    }

    public List<GenreResponse> genres() {
        return genres.findAllByOrderByNameAsc().stream().map(mapper::genre).toList();
    }

    public List<AdResponse> ads() {
        return settings.findById("ads.enabled").filter(value -> "true".equals(value.getValue()))
                .map(value -> ads.findByEnabledTrueOrderByIdAsc().stream().map(mapper::ad).toList()).orElseGet(List::of);
    }

    public Page<MovieResponse> searchMovies(MovieFilter filter) {
        Specification<Movie> search = CatalogSpecification.<Movie>search(filter.getSearch(), "title")
                .and(CatalogSpecification.ordered(filter, "title"));
        if (filter.getGenreId() != null) search = search.and((root, query, cb) -> cb.equal(root.get("genre").get("id"), filter.getGenreId()));
        if (filter.getStatus() != null) search = search.and((root, query, cb) -> cb.equal(root.get("published"), "PUBLISHED".equals(filter.getStatus())));
        return movies.findAll(search, page(filter)).map(mapper::movie);
    }

    public Page<GenreResponse> searchGenres(CatalogFilter filter) {
        return genres.findAll(CatalogSpecification.<Genre>search(filter.getSearch(), "name")
                .and(CatalogSpecification.ordered(filter, "name")), page(filter)).map(mapper::genre);
    }

    public Page<AdResponse> searchAds(AdFilter filter) {
        Specification<Ad> search = CatalogSpecification.<Ad>search(filter.getSearch(), "title")
                .and(CatalogSpecification.ordered(filter, "title"));
        if (filter.getStatus() != null) search = search.and((root, query, cb) -> cb.equal(root.get("enabled"), "ENABLED".equals(filter.getStatus())));
        return ads.findAll(search, page(filter)).map(mapper::ad);
    }

    private static PageRequest page(CatalogFilter filter) {
        return PageRequest.of(filter.getPageNo() == null ? 0 : filter.getPageNo() - 1,
                filter.getPageSize() == null ? 15 : filter.getPageSize());
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }
}
