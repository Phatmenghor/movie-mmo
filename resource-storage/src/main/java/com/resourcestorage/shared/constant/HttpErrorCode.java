package com.resourcestorage.shared.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatusCode;

@Getter
@RequiredArgsConstructor
public enum HttpErrorCode {
    BAD_REQUEST("Invalid request"),
    VALIDATION_FAILED("Check the information you entered"),
    AUTHENTICATION_REQUIRED("Sign in to continue"),
    FORBIDDEN("Access denied"),
    ACCESS_DENIED("Access denied"),
    NOT_FOUND("Record not found"),
    METHOD_NOT_ALLOWED("This request method is unavailable"),
    CONFLICT("The record conflicts with existing data"),
    UPLOAD_TOO_LARGE("The file is too large"),
    UNSUPPORTED_MEDIA_TYPE("The submitted content type is unsupported"),
    RATE_LIMITED("Try again in a minute"),
    SERVICE_UNAVAILABLE("The service is temporarily unavailable"),
    INTERNAL_ERROR("An unexpected error occurred"),
    REQUEST_FAILED("The request failed");

    private final String message;

    public static HttpErrorCode of(HttpStatusCode status) {
        return switch (status.value()) {
            case 400, 422 -> VALIDATION_FAILED;
            case 401 -> AUTHENTICATION_REQUIRED;
            case 403 -> ACCESS_DENIED;
            case 404 -> NOT_FOUND;
            case 405 -> METHOD_NOT_ALLOWED;
            case 409 -> CONFLICT;
            case 413 -> UPLOAD_TOO_LARGE;
            case 415 -> UNSUPPORTED_MEDIA_TYPE;
            case 429 -> RATE_LIMITED;
            case 502, 503, 504 -> SERVICE_UNAVAILABLE;
            default -> status.is5xxServerError() ? INTERNAL_ERROR : REQUEST_FAILED;
        };
    }
}
