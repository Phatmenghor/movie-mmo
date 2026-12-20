package com.movie.features.auth.controller;
import com.movie.config.Security;
import com.movie.shared.error.Errors;
import com.movie.features.auth.service.AuthService;
import com.movie.features.auth.dto.request.Credentials;

import com.movie.security.LoginLimiter;
import com.movie.shared.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController

@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String COOKIE = "sm-refresh";
    private final AuthService auth;
    private final LoginLimiter limiter;
    private final String origin;

    public AuthController(AuthService auth, LoginLimiter limiter, @Value("${PUBLIC_SITE_URL:http://localhost:3300}") String origin) {
        this.auth = auth;
        this.limiter = limiter;
        this.origin = origin.replaceAll("/+$", "");
    }


    @PostMapping("/login")
    public ResponseEntity<ApiResponse<?>> login(@jakarta.validation.Valid @RequestBody Credentials credentials, @CookieValue(name = COOKIE, required = false) String previous,
                            HttpServletRequest request) {
        checkOrigin(request);
        if (!limiter.allowed(request.getRemoteAddr())) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        var session = auth.login(credentials.email(), credentials.password(), previous);
        if (session == null) return result(request, 401, Errors.body(request, "INVALID_CREDENTIALS"), null, 0);
        return result(request, 200, ApiResponse.success(Errors.message(request, "SIGNED_IN"), session.response()), session.refreshToken(), session.maxAgeSeconds());
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<?>> refresh(@CookieValue(name = COOKIE, required = false) String token, HttpServletRequest request) {
        checkOrigin(request);
        var session = auth.refresh(token);
        if (session == null) return result(request, 401, Errors.body(request, "SESSION_EXPIRED"), "", 0);
        return result(request, 200, ApiResponse.success(Errors.message(request, "SESSION_REFRESHED"), session.response()), session.refreshToken(), session.maxAgeSeconds());
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<?>> logout(@CookieValue(name = COOKIE, required = false) String token,
                             @AuthenticationPrincipal Security.Principal actor, HttpServletRequest request) {
        checkOrigin(request);
        auth.logout(token, actor);
        return result(request, 200, ApiResponse.success(Errors.message(request, "SIGNED_OUT")), "", 0);
    }

    private ResponseEntity<ApiResponse<?>> result(HttpServletRequest request, int status, ApiResponse<?> body, String token, long seconds) {
        var response = ResponseEntity.status(status).cacheControl(CacheControl.noStore());
        if (token != null) response.header(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, token)
                .path("/api/v1/auth").httpOnly(true).secure(origin.startsWith("https://") || request.isSecure())
                .sameSite("Strict").maxAge(Duration.ofSeconds(seconds)).build().toString());
        return response.body(body);
    }

    private void checkOrigin(HttpServletRequest request) {
        String supplied = request.getHeader("Origin");
        if ((supplied != null && !origin.equals(supplied)) ||
                !"ShadowMovies".equals(request.getHeader("X-Requested-With"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
