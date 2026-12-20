package com.resourcestorage.shared.specification;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

import org.hibernate.query.criteria.JpaExpression;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.Locale;

/**
 * Shared building blocks for every feature's {@code *Specification}. Each helper is a no-op when
 * its value is empty, so a filter DTO can be applied field by field without null checks in the
 * services.
 */
public class BaseSpecification {

    protected BaseSpecification() {}

    /** Filters out soft-deleted entities ({@code isDeleted = false}). */
    public static <T> Specification<T> active() {
        return (root, query, cb) -> cb.equal(root.get("isDeleted"), false);
    }

    /**
     * Case-insensitive "contains" over any of the given fields (dotted paths such as {@code
     * category.slug} work). SQL wildcards typed by the user are removed, null columns count as
     * empty, and a blank term adds no filter.
     */
    public static <T> Specification<T> search(String term, String... fields) {
        String pattern = likePattern(term);
        if (pattern == null) return (root, query, cb) -> cb.conjunction();
        return (root, query, cb) ->
                cb.or(
                        Arrays.stream(fields)
                                .map(
                                        f ->
                                                cb.like(
                                                        cb.lower(
                                                                cb.coalesce(
                                                                        ((JpaExpression<?>)
                                                                                        path(
                                                                                                root,
                                                                                                f))
                                                                                .cast(String.class),
                                                                        "")),
                                                        pattern))
                                .toArray(jakarta.persistence.criteria.Predicate[]::new));
    }

    /** Case-insensitive literal substring match across the given text fields. */
    public static <T> Specification<T> containsText(String term, String... fields) {
        if (term == null || term.isBlank()) return Specification.unrestricted();
        String needle = term.strip().toLowerCase(Locale.ROOT);
        return (root, query, cb) ->
                cb.or(
                        Arrays.stream(fields)
                                .map(
                                        field ->
                                                cb.gt(
                                                        cb.locate(
                                                                cb.lower(
                                                                        path(root, field)
                                                                                .as(String.class)),
                                                                needle),
                                                        0))
                                .toArray(jakarta.persistence.criteria.Predicate[]::new));
    }

    /** {@code field = value}, skipped when the value is null (or a blank string). */
    public static <T> Specification<T> equalIfPresent(String field, Object value) {
        if (value == null || (value instanceof String s && s.isBlank()))
            return (root, query, cb) -> cb.conjunction();
        return (root, query, cb) -> cb.equal(path(root, field), value);
    }

    /**
     * {@code field = VALUE} for upper-case codes (roles, actions, providers), skipped when blank.
     */
    public static <T> Specification<T> codeIfPresent(String field, String value) {
        return equalIfPresent(field, value == null ? null : value.trim().toUpperCase(Locale.ROOT));
    }

    /** "%term%" in lower case with % and _ removed, or null for a blank term. */
    public static String likePattern(String term) {
        if (term == null || term.isBlank()) return null;
        return "%" + term.trim().toLowerCase(Locale.ROOT).replace("%", "").replace("_", "") + "%";
    }

    private static Path<?> path(Root<?> root, String dotted) {
        Path<?> p = root;
        for (String part : dotted.split("[.]")) p = p.get(part);
        return p;
    }
}
