package com.resourcestorage.global.aop;

import lombok.extern.slf4j.Slf4j;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class ApiLoggingAspect {
    @Around(
            "within(@org.springframework.web.bind.annotation.RestController"
                    + " com.resourcestorage.features..*)")
    public Object api(ProceedingJoinPoint operation) throws Throwable {
        return monitor(operation, true);
    }

    @Around(
            "within(@org.springframework.stereotype.Service com.resourcestorage.features..*) &&"
                    + " execution(public * *(..))")
    public Object service(ProceedingJoinPoint operation) throws Throwable {
        return monitor(operation, false);
    }

    private Object monitor(ProceedingJoinPoint operation, boolean api) throws Throwable {
        long start = System.nanoTime();
        String method = operation.getSignature().toShortString();
        try {
            Object result = operation.proceed();
            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (api) {
                String outcome =
                        result instanceof ResponseEntity<?> response
                                ? response.getStatusCode().toString()
                                : "success";
                log.info("Storage API {} outcome={} durationMs={}", method, outcome, duration);
            } else {
                log.debug("Storage service {} outcome=success durationMs={}", method, duration);
            }
            return result;
        } catch (Throwable error) {
            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            String outcome = error.getClass().getSimpleName();
            if (api)
                log.info("Storage API {} failureType={} durationMs={}", method, outcome, duration);
            else
                log.debug(
                        "Storage service {} failureType={} durationMs={}",
                        method,
                        outcome,
                        duration);
            throw error;
        }
    }
}
