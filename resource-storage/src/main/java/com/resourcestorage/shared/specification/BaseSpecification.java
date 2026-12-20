package com.resourcestorage.shared.specification;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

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

    private static Path<?> path(Root<?> root, String dotted) {
        Path<?> p = root;
        for (String part : dotted.split("[.]")) p = p.get(part);
        return p;
    }
}
