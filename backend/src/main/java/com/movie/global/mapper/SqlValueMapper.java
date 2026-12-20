package com.movie.global.mapper;

import org.mapstruct.Condition;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/** Scalar conversions at the boundary of native SQL projections. */
public final class SqlValueMapper {
    private SqlValueMapper() {}

    @Condition
    public static boolean hasValue(Object value) {
        return value != null;
    }

    public static String text(Object value) {
        return (String) value;
    }

    public static UUID uuid(Object value) {
        return (UUID) value;
    }

    public static Boolean bool(Object value) {
        return (Boolean) value;
    }

    public static Integer integer(Object value) {
        return value == null ? null : ((Number) value).intValue();
    }

    public static Long longNumber(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    public static Instant instant(Object value) {
        return switch (value) {
            case Timestamp timestamp -> timestamp.toInstant();
            case Instant instant -> instant;
            case OffsetDateTime offset -> offset.toInstant();
            case LocalDateTime local -> local.toInstant(ZoneOffset.UTC);
            case null -> null;
            default ->
                    throw new IllegalArgumentException(
                            "Unsupported SQL timestamp type: " + value.getClass().getName());
        };
    }

    public static List<String> strings(Object value) {
        return value == null ? null : ((List<?>) value).stream().map(String.class::cast).toList();
    }
}
