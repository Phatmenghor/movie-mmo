package com.resourcestorage.shared.error;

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

    public HttpErrorCode code() {
        return code;
    }

    public Map<String, String> fields() {
        return fields;
    }
}
