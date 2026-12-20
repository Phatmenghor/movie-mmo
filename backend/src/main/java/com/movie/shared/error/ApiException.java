package com.movie.shared.error;

import com.movie.shared.constant.HttpErrorCode;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

public final class ApiException extends ResponseStatusException {
    private final String code;
    private final Map<String, String> fields;

    public ApiException(
            HttpStatusCode status, String code, String message, Map<String, String> fields) {
        this(status, code, message, fields, null);
    }

    public ApiException(HttpStatusCode status, HttpErrorCode code, Throwable cause) {
        this(status, code.name(), null, Map.of(), cause);
    }

    private ApiException(
            HttpStatusCode status,
            String code,
            String message,
            Map<String, String> fields,
            Throwable cause) {
        super(status, message, cause);
        this.code = code;
        this.fields = Map.copyOf(fields);
    }

    public String code() {
        return code;
    }

    public Map<String, String> fields() {
        return fields;
    }
}
