package com.resourcestorage.shared.domain;

import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import lombok.extern.slf4j.Slf4j;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JPA entity listener that trims {@link String} fields unless annotated with {@link
 * PreserveWhitespace} before every {@code INSERT} ({@link PrePersist}) and {@code UPDATE} ({@link
 * PreUpdate}).
 *
 * <p>Request strings are normalized by {@code WebMvcConfig}. Entities inherit this listener from
 * {@link BaseUUIDEntity} or register it directly. Identifiers are excluded from normalization.
 *
 * <p>Behaviour:
 *
 * <ul>
 *   <li>{@code " hello "} → {@code "hello"}
 *   <li>{@code " "} (blank) → {@code null}
 *   <li>{@code null} → {@code null} (unchanged)
 * </ul>
 */
@Slf4j
public class StringTrimEntityListener {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    public @interface PreserveWhitespace {}

    // Cache reflected fields per class to avoid repeated reflection on every save
    private static final Map<Class<?>, List<Field>> FIELD_CACHE = new ConcurrentHashMap<>();

    @PrePersist
    @PreUpdate
    public void trimStringFields(Object entity) {
        if (entity == null) return;
        List<Field> fields = getStringFields(entity.getClass());
        for (Field field : fields) {
            try {
                String value = (String) field.get(entity);
                if (value == null) continue;
                String trimmed = value.strip();
                field.set(entity, trimmed.isEmpty() ? null : trimmed);
            } catch (IllegalAccessException e) {
                log.debug(
                        "Could not trim field [{}.{}]: {}",
                        entity.getClass().getSimpleName(),
                        field.getName(),
                        e.getMessage());
            }
        }
    }

    /**
     * Collects all {@link String} fields from the class hierarchy (entity + all superclasses),
     * makes them accessible, and caches the result.
     */
    private static List<Field> getStringFields(Class<?> clazz) {
        return FIELD_CACHE.computeIfAbsent(
                clazz,
                c -> {
                    List<Field> fields = new ArrayList<>();
                    Class<?> cursor = c;
                    while (cursor != null && cursor != Object.class) {
                        for (Field field : cursor.getDeclaredFields()) {
                            if (field.getType() == String.class
                                    && !Modifier.isStatic(field.getModifiers())
                                    && !field.isAnnotationPresent(Id.class)
                                    && !field.isAnnotationPresent(PreserveWhitespace.class)) {
                                field.setAccessible(true);
                                fields.add(field);
                            }
                        }
                        cursor = cursor.getSuperclass();
                    }
                    return fields;
                });
    }
}
