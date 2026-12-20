package com.movie.features.catalog.specification;

import com.movie.features.catalog.dto.request.CatalogFilter;
import jakarta.persistence.criteria.Expression;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class CatalogSpecification {
    private CatalogSpecification() {}

    public static <T> Specification<T> search(String term, String name) {
        return (root, query, cb) -> {
            if (term == null || term.isBlank()) return cb.conjunction();
            String needle = term.strip().toLowerCase(Locale.ROOT);
            return cb.or(cb.gt(cb.locate(cb.lower(root.<String>get(name)), needle), 0),
                    cb.gt(cb.locate(cb.lower(root.<String>get(name + "Km")), needle), 0));
        };
    }

    public static <T> Specification<T> ordered(CatalogFilter filter, String name) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class) {
                boolean ascending = "ASC".equalsIgnoreCase(filter.getSortDirection());
                Expression<?> field;
                if ("id".equals(filter.getSortBy())) field = root.get("id");
                else if ("km".equals(filter.getLocale())) field = cb.coalesce(cb.nullif(root.<String>get(name + "Km"), ""), root.get(name));
                else field = root.get(name);
                query.orderBy(ascending ? cb.asc(field) : cb.desc(field),
                        ascending ? cb.asc(root.get("id")) : cb.desc(root.get("id")));
            }
            return cb.conjunction();
        };
    }
}
