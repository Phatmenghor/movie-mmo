package com.resourcestorage.exception;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.ServletWebRequest;

@RestController
public class ApiErrorController implements ErrorController {
    private final ApiErrorHandler errors;

    public ApiErrorController(ApiErrorHandler errors) {
        this.errors = errors;
    }

    @RequestMapping("${server.error.path:/error}")
    ResponseEntity<?> error(HttpServletRequest request) {
        var webRequest = new ServletWebRequest(request);
        var attribute = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        var failure = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        while (failure instanceof ServletException wrapper && wrapper.getCause() != null) {
            failure = wrapper.getCause();
        }
        HttpStatusCode status =
                attribute instanceof Integer code
                        ? HttpStatusCode.valueOf(code)
                        : failure instanceof Throwable
                                ? HttpStatus.INTERNAL_SERVER_ERROR
                                : HttpStatus.NOT_FOUND;
        if (failure instanceof Exception exception) {
            return errors.applicationError(exception, status, webRequest);
        }
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_JSON)
                .body(errors.failure(status, webRequest));
    }
}
