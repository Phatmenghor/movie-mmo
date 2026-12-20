package com.movie.features.auth.component;

import com.movie.features.auth.constant.AuthHttp;
import com.movie.shared.security.LoginLimiter;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class AuthRequestPolicy {
    private final LoginLimiter limiter;
    private final String origin;

    public AuthRequestPolicy(LoginLimiter limiter, @Value("${PUBLIC_SITE_URL}") String origin) {
        this.limiter = limiter;
        this.origin = origin.replaceAll("/+$", "");
    }

    public void checkOrigin(HttpServletRequest request) {
        String supplied = request.getHeader(HttpHeaders.ORIGIN);
        if ((supplied != null && !origin.equals(supplied))
                || !AuthHttp.REQUEST_MARKER_VALUE.equals(
                        request.getHeader(AuthHttp.REQUEST_MARKER))) {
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
        return origin.startsWith("https://") || request.isSecure();
    }
}
