package com.movie.features.catalog.specification;

import com.movie.features.catalog.dto.filter.AdFilter;
import com.movie.features.catalog.dto.filter.CatalogFilter;
import com.movie.features.catalog.dto.filter.MovieFilter;
import com.movie.features.catalog.dto.filter.MovieQuery;
import com.movie.features.catalog.models.Ad;
import com.movie.features.catalog.models.Genre;
import com.movie.features.catalog.models.Movie;
import com.movie.global.specification.BaseSpecification;

import jakarta.persistence.criteria.Expression;

import org.springframework.data.jpa.domain.Specification;

public final class CatalogSpecification extends BaseSpecification {
    private CatalogSpecification() {}

    public static Specification<Movie> publicMovies(MovieQuery query) {
        return published()
                .and(containsText(query.getQ(), "title", "titleKm"))
                .and(equalIfPresent("genre.id", query.getGenre()));
    }

    public static Specification<Movie> published() {
        return equalIfPresent("published", true);
    }

    public static Specification<Movie> adminMovies(MovieFilter filter) {
        Boolean published =
                filter.getStatus() == null ? null : "PUBLISHED".equals(filter.getStatus());
        return CatalogSpecification.<Movie>containsText(filter.getSearch(), "title", "titleKm")
                .and(equalIfPresent("genre.id", filter.getGenreId()))
                .and(equalIfPresent("published", published))
                .and(ordered(filter, "title"));
    }

    public static Specification<Genre> adminGenres(CatalogFilter filter) {
        return CatalogSpecification.<Genre>containsText(filter.getSearch(), "name", "nameKm")
                .and(ordered(filter, "name"));
    }

    public static Specification<Ad> adminAds(AdFilter filter) {
        Boolean enabled = filter.getStatus() == null ? null : "ENABLED".equals(filter.getStatus());
        return CatalogSpecification.<Ad>containsText(filter.getSearch(), "title", "titleKm")
                .and(equalIfPresent("enabled", enabled))
                .and(ordered(filter, "title"));
    }

    private static <T> Specification<T> ordered(CatalogFilter filter, String name) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class) {
                boolean ascending = "ASC".equalsIgnoreCase(filter.getSortDirection());
                Expression<?> field;
                if ("id".equals(filter.getSortBy())) field = root.get("id");
                else if ("km".equals(filter.getLocale()))
                    field =
                            cb.coalesce(
                                    cb.nullif(root.<String>get(name + "Km"), ""), root.get(name));
                else field = root.get(name);
                query.orderBy(
                        ascending ? cb.asc(field) : cb.desc(field),
                        ascending ? cb.asc(root.get("id")) : cb.desc(root.get("id")));
            }
            return cb.conjunction();
        };
    }
}
