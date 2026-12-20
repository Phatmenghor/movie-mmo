package com.movie.global.aop;

import com.movie.global.dto.ApiResponse;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/**
 * Logs operation, outcome and duration without arguments, bodies, headers or exception messages.
 */
@Aspect
@Component
public class ApiLoggingAspect {
    private static final Logger LOG = LoggerFactory.getLogger(ApiLoggingAspect.class);

    @Around("within(@org.springframework.web.bind.annotation.RestController com.movie..*)")
    public Object controller(ProceedingJoinPoint join) throws Throwable {
        return log(join, true);
    }

    @Around(
            "within(@org.springframework.stereotype.Service com.movie.features..*) &&"
                    + " execution(public * *(..))")
    public Object service(ProceedingJoinPoint join) throws Throwable {
        return log(join, false);
    }

    private Object log(ProceedingJoinPoint join, boolean controller) throws Throwable {
        long started = System.nanoTime();
        String method = join.getSignature().toShortString();
        try {
            Object result = join.proceed();
            if (controller) {
                String outcome =
                        result instanceof ResponseEntity<?> response
                                ? String.valueOf(response.getStatusCode().value())
                                : result instanceof ApiResponse<?> response && !response.isSuccess()
                                        ? "failure"
                                        : "success";
                LOG.info("API {} outcome={} durationMs={}", method, outcome, elapsed(started));
            } else {
                LOG.debug("Service {} durationMs={}", method, elapsed(started));
            }
            return result;
        } catch (Throwable error) {
            if (controller)
                LOG.info(
                        "API {} failureType={} durationMs={}",
                        method,
                        error.getClass().getSimpleName(),
                        elapsed(started));
            else
                LOG.debug(
                        "Service {} failureType={} durationMs={}",
                        method,
                        error.getClass().getSimpleName(),
                        elapsed(started));
            throw error;
        }
    }

    private long elapsed(long started) {
        return (System.nanoTime() - started) / 1_000_000;
    }
}
