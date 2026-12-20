package com.movie.features.masterdata.specification;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.filter.MovieFilter;
import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.models.Movie;
import com.movie.shared.domain.BaseUUIDEntity;
import com.movie.shared.specification.BaseSpecification;

import jakarta.persistence.criteria.Expression;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class CatalogSpecification extends BaseSpecification {
    private CatalogSpecification() {}

    public static Specification<Movie> publicMovies(MovieQuery query) {
        return CatalogSpecification.<Movie>active()
                .and(containsText(query.getQ(), "title"))
                .and(
                        movieAssociations(
                                query.getCategory(), query.getMovieType(), query.getGroup()));
    }

    public static Specification<Movie> adminMovies(MovieFilter filter) {
        return CatalogSpecification.<Movie>active()
                .and(containsText(filter.getSearch(), "title"))
                .and(
                        movieAssociations(
                                filter.getCategoryId(),
                                filter.getMovieTypeId(),
                                filter.getGroupId()))
                .and(
                        ordered(
                                filter.getSortBy(),
                                filter.getSortDirection(),
                                filter.getLocale(),
                                "title",
                                "catalogId",
                                false));
    }

    public static Specification<Movie> movieAssociations(
            Long category, Long movieType, Long group) {
        return CatalogSpecification.<Movie>equalIfPresent("category.catalogId", category)
                .and(equalIfPresent("movieType.catalogId", movieType))
                .and(equalIfPresent("group.catalogId", group));
    }

    public static Specification<Movie> homeGroup(String groupName) {
        return (root, query, cb) -> {
            var group = root.join("group");
            return cb.and(
                    cb.equal(cb.lower(group.get("name")), groupName.toLowerCase(Locale.ROOT)),
                    cb.equal(group.get("status"), "ACTIVE"),
                    cb.isFalse(group.get("isDeleted")));
        };
    }

    public static <T extends BaseUUIDEntity> Specification<T> adminNamedEntries(
            CatalogFilter filter) {
        return CatalogSpecification.<T>active()
                .and(containsText(filter.getSearch(), "name", "nameKm"))
                .and(
                        ordered(
                                filter.getSortBy(),
                                filter.getSortDirection(),
                                filter.getLocale(),
                                "name",
                                "catalogId",
                                true));
    }

    public static <T extends BaseUUIDEntity> Specification<T> publishedNamedEntries() {
        return CatalogSpecification.<T>active().and(equalIfPresent("status", "ACTIVE"));
    }

    public static PageRequest page(CatalogFilter filter) {
        return page(filter.getPageNo(), filter.getPageSize());
    }

    public static PageRequest page(MovieFilter filter) {
        return page(filter.getPageNo(), filter.getPageSize());
    }

    private static PageRequest page(Integer pageNo, Integer pageSize) {
        return PageRequest.of(
                pageNo == null ? 0 : pageNo - 1, pageSize == null ? 15 : pageSize);
    }

    private static <T> Specification<T> ordered(
            String sortBy,
            String sortDirection,
            String locale,
            String name,
            String id,
            boolean localized) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class) {
                boolean ascending = "ASC".equalsIgnoreCase(sortDirection);
                Expression<?> field;
                if ("id".equals(sortBy)) field = root.get(id);
                else if ("createdAt".equals(sortBy)) field = root.get("createdAt");
                else if (localized && "km".equals(locale))
                    field =
                            cb.coalesce(
                                    cb.nullif(root.<String>get(name + "Km"), ""), root.get(name));
                else field = root.get(name);
                query.orderBy(
                        ascending ? cb.asc(field) : cb.desc(field),
                        ascending ? cb.asc(root.get(id)) : cb.desc(root.get(id)));
            }
            return cb.conjunction();
        };
    }
}
