package com.resourcestorage.shared.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Standard API response envelope used by all endpoints.
 *
 * <p>Success shape: { "success": true, "message": "...", "data": {...}, "timestamp": "..." }
 * Failure shape: { "success": false, "message": "...", "data": {...}, "timestamp": "..." }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;

    @Builder.Default
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            timezone = "Asia/Phnom_Penh")
    private ZonedDateTime timestamp = ZonedDateTime.now(ZoneId.of("Asia/Phnom_Penh"));

    // ─── Success factories ───────────────────────────────────────────────────

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(ZonedDateTime.now(ZoneId.of("Asia/Phnom_Penh")))
                .build();
    }

    public static <T> ApiResponse<T> success(String message) {
        return success(message, null);
    }

    // ─── Failure factories ───────────────────────────────────────────────────

    public static <T> ApiResponse<T> failure(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(ZonedDateTime.now(ZoneId.of("Asia/Phnom_Penh")))
                .build();
    }

    public static <T> ApiResponse<T> failure(String message, T details) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .data(details)
                .timestamp(ZonedDateTime.now(ZoneId.of("Asia/Phnom_Penh")))
                .build();
    }
}
