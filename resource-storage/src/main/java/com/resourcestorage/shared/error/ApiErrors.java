package com.resourcestorage.shared.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.shared.constant.HttpErrorCode;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.shared.dto.ErrorDetails;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class ApiErrors extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception error, Object body, HttpHeaders headers,
                                                            HttpStatusCode status, WebRequest request) {
        String reason = error instanceof ResponseStatusException explicit && status.is4xxClientError()
                ? explicit.getReason() : null;
        if (status.is5xxServerError()) log.error("Request failed with HTTP {}", status.value(), error);
        Object failure = envelope(status, reason);
        if (error instanceof org.springframework.web.bind.MethodArgumentNotValidException invalid) {
            var fields = new java.util.LinkedHashMap<String, String>();
            invalid.getBindingResult().getFieldErrors().forEach(field ->
                    fields.putIfAbsent(field.getField(), java.util.Objects.toString(field.getDefaultMessage(), "Invalid value")));
            var code = HttpErrorCode.of(status);
            failure = ApiResponse.failure(code.getMessage(), new ErrorDetails(code.name(), fields));
        }
        return super.handleExceptionInternal(error, failure, noStore(headers), status, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> invalid() { return respond(HttpStatus.BAD_REQUEST); }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> denied() { return respond(HttpStatus.FORBIDDEN); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> conflict() { return respond(HttpStatus.CONFLICT); }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<ErrorDetails>> unexpected(Exception error) {
        log.error("Unhandled request error", error);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public static void write(ObjectMapper mapper, HttpServletResponse response, HttpStatus status) throws IOException {
        response.setStatus(status.value());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), envelope(status, null));
    }

    private static ResponseEntity<ApiResponse<ErrorDetails>> respond(HttpStatus status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(envelope(status, null));
    }

    private static ApiResponse<ErrorDetails> envelope(HttpStatusCode status, String reason) {
        var code = HttpErrorCode.of(status);
        return ApiResponse.failure(reason == null || reason.isBlank() ? code.getMessage() : reason, new ErrorDetails(code.name()));
    }

    private static HttpHeaders noStore(HttpHeaders headers) {
        var result = new HttpHeaders();
        result.putAll(headers);
        result.setCacheControl(CacheControl.noStore());
        result.setContentType(MediaType.APPLICATION_JSON);
        return result;
    }
}
