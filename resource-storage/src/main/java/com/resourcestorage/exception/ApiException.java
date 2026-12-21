package com.resourcestorage.exception;

import com.resourcestorage.shared.constant.HttpErrorCode;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

public final class ApiException extends ResponseStatusException {
    private final HttpErrorCode code;
    private final Map<String, String> fields;

    public ApiException(
            HttpStatus status, HttpErrorCode code, String message, Map<String, String> fields) {
        this(status, code, message, fields, null);
    }

    public ApiException(HttpStatus status, HttpErrorCode code, Throwable cause) {
        this(status, code, null, Map.of(), cause);
    }

    private ApiException(
            HttpStatus status,
            HttpErrorCode code,
            String message,
            Map<String, String> fields,
            Throwable cause) {
        super(status, message, cause);
        this.code = code;
        this.fields = Map.copyOf(fields);
    }

    public static ApiException badRequest(String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST, HttpErrorCode.BAD_REQUEST, message, Map.of());
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, HttpErrorCode.FORBIDDEN, message, Map.of());
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, HttpErrorCode.NOT_FOUND, message, Map.of());
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, HttpErrorCode.CONFLICT, message, Map.of());
    }

    public HttpErrorCode code() {
        return code;
    }

    public Map<String, String> fields() {
        return fields;
    }
}
