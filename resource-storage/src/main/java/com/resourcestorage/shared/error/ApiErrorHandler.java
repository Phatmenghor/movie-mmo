package com.resourcestorage.shared.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.shared.constant.HttpErrorCode;
import com.resourcestorage.shared.dto.ApiResponse;
import com.resourcestorage.shared.dto.ErrorDetails;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;

import lombok.extern.slf4j.Slf4j;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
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
import java.util.Objects;

@Slf4j
public abstract class ApiErrorHandler extends ResponseEntityExceptionHandler {
    protected String errorCode(HttpStatusCode status, Exception error, WebRequest request) {
        if (error instanceof ApiException explicit) return explicit.code().name();
        return HttpErrorCode.of(status).name();
    }

    protected String errorMessage(String code, String reason, WebRequest request) {
        return reason == null || reason.isBlank()
                ? HttpErrorCode.valueOf(code).getMessage()
                : reason;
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
        if (error instanceof ErrorResponse response) {
            return handleExceptionInternal(
                    error, null, response.getHeaders(), response.getStatusCode(), request);
        }
        HttpStatus status =
                switch (error) {
                    case AccessDeniedException _ -> HttpStatus.FORBIDDEN;
                    case DataIntegrityViolationException _ -> HttpStatus.CONFLICT;
                    case OptimisticLockingFailureException _ -> HttpStatus.CONFLICT;
                    case ConstraintViolationException _ -> HttpStatus.BAD_REQUEST;
                    case MethodArgumentTypeMismatchException _ -> HttpStatus.BAD_REQUEST;
                    case MultipartException _ -> HttpStatus.BAD_REQUEST;
                    default -> HttpStatus.INTERNAL_SERVER_ERROR;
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
            case MethodArgumentNotValidException invalid ->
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
            case MissingServletRequestParameterException missing ->
                    fields.put(missing.getParameterName(), "Required");
            case MissingServletRequestPartException missing ->
                    fields.put(missing.getRequestPartName(), "Required");
            default -> {}
        }
        return fields;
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
