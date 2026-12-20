package com.resourcestorage.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.resourcestorage.global.constant.HttpErrorCode;
import com.resourcestorage.global.dto.ApiResponse;
import com.resourcestorage.global.dto.ErrorDetails;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;

import lombok.extern.slf4j.Slf4j;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.MissingRequestCookieException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

@Slf4j
public abstract class ApiErrorHandler extends ResponseEntityExceptionHandler {
    protected String errorCode(HttpStatusCode status, Exception error, WebRequest request) {
        if (error instanceof ApiException explicit) return explicit.code().name();
        return HttpErrorCode.of(status).name();
    }

    protected String errorMessage(String code, String reason, WebRequest request) {
        if (reason != null && !reason.isBlank()) return reason;
        try {
            return HttpErrorCode.valueOf(code).getMessage();
        } catch (IllegalArgumentException unknown) {
            return HttpErrorCode.REQUEST_FAILED.getMessage();
        }
    }

    public final ApiResponse<ErrorDetails> failure(HttpStatusCode status, WebRequest request) {
        return failure(status, null, request, Map.of());
    }

    private ApiResponse<ErrorDetails> failure(
            HttpStatusCode status,
            Exception error,
            WebRequest request,
            Map<String, String> fields) {
        String code = errorCode(status, error, request);
        String reason =
                error instanceof ResponseStatusException explicit && status.is4xxClientError()
                        ? explicit.getReason()
                        : null;
        return ApiResponse.failure(
                errorMessage(code, reason, request), new ErrorDetails(code, fields));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception error,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        if (status.is5xxServerError())
            log.error(
                    "Request failed with HTTP {} ({})",
                    status.value(),
                    error.getClass().getSimpleName());
        var result = new HttpHeaders();
        result.putAll(headers);
        result.setCacheControl(CacheControl.noStore());
        result.setContentType(MediaType.APPLICATION_JSON);
        return super.handleExceptionInternal(
                error,
                failure(
                        status,
                        error,
                        request,
                        status.is4xxClientError() ? fields(error) : Map.of()),
                result,
                status,
                request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> applicationError(Exception error, WebRequest request) {
        return applicationError(error, HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    final ResponseEntity<Object> applicationError(
            Exception error, HttpStatusCode fallback, WebRequest request) {
        if (error instanceof ErrorResponse response) {
            return handleExceptionInternal(
                    error, null, response.getHeaders(), response.getStatusCode(), request);
        }
        HttpStatusCode status =
                switch (error) {
                    case AuthenticationException _ -> HttpStatus.UNAUTHORIZED;
                    case AccessDeniedException _ -> HttpStatus.FORBIDDEN;
                    case DataIntegrityViolationException _, OptimisticLockingFailureException _ ->
                            HttpStatus.CONFLICT;
                    case DataAccessResourceFailureException _, QueryTimeoutException _ ->
                            HttpStatus.SERVICE_UNAVAILABLE;
                    case EntityNotFoundException _, NoSuchElementException _ ->
                            HttpStatus.NOT_FOUND;
                    case ConstraintViolationException _,
                            MethodArgumentTypeMismatchException _,
                            HttpMessageNotReadableException _,
                            BindException _,
                            MultipartException _,
                            IllegalArgumentException _ ->
                            HttpStatus.BAD_REQUEST;
                    default -> fallback;
                };
        return handleExceptionInternal(error, null, HttpHeaders.EMPTY, status, request);
    }

    public final void write(
            ObjectMapper mapper,
            HttpServletResponse response,
            HttpStatus status,
            WebRequest request)
            throws IOException {
        response.setStatus(status.value());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), failure(status, request));
    }

    private static Map<String, String> fields(Exception error) {
        var fields = new LinkedHashMap<String, String>();
        switch (error) {
            case ApiException explicit -> fields.putAll(explicit.fields());
            case BindException invalid ->
                    invalid.getBindingResult()
                            .getFieldErrors()
                            .forEach(field -> put(fields, field.getField(), field));
            case HandlerMethodValidationException invalid ->
                    invalid.getParameterValidationResults()
                            .forEach(
                                    parameter -> {
                                        if (parameter instanceof ParameterErrors binding) {
                                            for (FieldError field : binding.getFieldErrors())
                                                put(fields, field.getField(), field);
                                        } else {
                                            String name =
                                                    parameter
                                                            .getMethodParameter()
                                                            .getParameterName();
                                            if (name != null)
                                                parameter
                                                        .getResolvableErrors()
                                                        .forEach(
                                                                message ->
                                                                        put(fields, name, message));
                                        }
                                    });
            case ConstraintViolationException invalid ->
                    invalid.getConstraintViolations()
                            .forEach(
                                    violation -> {
                                        String name = null;
                                        for (var node : violation.getPropertyPath()) {
                                            if (node.getKind() == ElementKind.PARAMETER
                                                    || node.getKind() == ElementKind.PROPERTY)
                                                name = node.getName();
                                        }
                                        if (name != null)
                                            fields.putIfAbsent(name, violation.getMessage());
                                    });
            case MethodArgumentTypeMismatchException invalid ->
                    fields.put(invalid.getName(), "Invalid value");
            case HttpMessageNotReadableException invalid -> {
                if (invalid.getCause() instanceof MismatchedInputException mismatch) {
                    String path = jsonPath(mismatch);
                    if (!path.isEmpty()) fields.put(path, "Invalid value");
                }
            }
            case MissingServletRequestParameterException missing ->
                    fields.put(missing.getParameterName(), "Required");
            case MissingRequestHeaderException missing ->
                    fields.put(missing.getHeaderName(), "Required");
            case MissingRequestCookieException missing ->
                    fields.put(missing.getCookieName(), "Required");
            case MissingPathVariableException missing ->
                    fields.put(missing.getVariableName(), "Required");
            case MissingServletRequestPartException missing ->
                    fields.put(missing.getRequestPartName(), "Required");
            default -> {}
        }
        return fields;
    }

    private static String jsonPath(MismatchedInputException error) {
        var path = new StringBuilder();
        for (JsonMappingException.Reference reference : error.getPath()) {
            if (reference.getFieldName() != null) {
                if (!path.isEmpty()) path.append('.');
                path.append(reference.getFieldName());
            } else if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            }
        }
        if (path.isEmpty() && error instanceof UnrecognizedPropertyException unknown)
            return unknown.getPropertyName();
        return path.toString();
    }

    private static void put(
            Map<String, String> fields, String name, MessageSourceResolvable error) {
        String message =
                error instanceof FieldError field && field.isBindingFailure()
                        ? "Invalid value"
                        : Objects.toString(error.getDefaultMessage(), "Invalid value");
        fields.putIfAbsent(name, message);
    }
}
