package com.movie.global.component;

import com.movie.global.constant.AuthHttp;
import com.movie.security.LoginLimiter;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AuthRequestPolicy {
    private final LoginLimiter limiter;

    public AuthRequestPolicy(LoginLimiter limiter) {
        this.limiter = limiter;
    }

    public void checkOrigin(HttpServletRequest request) {
        if (!AuthHttp.REQUEST_MARKER_VALUE.equals(request.getHeader(AuthHttp.REQUEST_MARKER))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    public void checkLoginLimit(HttpServletRequest request) {
        if (!limiter.allowed(request.getRemoteAddr())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        }
    }

    public boolean secureCookie(HttpServletRequest request) {
        return request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
    }
}
