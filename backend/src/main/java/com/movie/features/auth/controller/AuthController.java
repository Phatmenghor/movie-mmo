package com.movie.features.auth.controller;
import com.movie.Security;
import com.movie.Errors;
import com.movie.features.auth.service.AuthService;
import com.movie.features.auth.dto.AuthDtos.Credentials;

import com.movie.security.LoginLimiter;
import com.movie.shared.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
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


    @PostMapping({"/api/v1/auth/login", "/api/auth/login"})
    ResponseEntity<?> login(@RequestBody Credentials credentials, @CookieValue(name = COOKIE, required = false) String previous,
                            HttpServletRequest request) {
        boolean legacy = request.getServletPath().equals("/api/auth/login");
        checkOrigin(request, !legacy);
        if (!limiter.allowed(request.getRemoteAddr())) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Try again in a minute");
        var session = auth.login(credentials.email(), credentials.password(), previous);
        if (session == null) return result(request, 401, Errors.body(request, "INVALID_CREDENTIALS"), null, 0);
        if (legacy) {
            var data = new LinkedHashMap<String, Object>();
            data.put("token", session.response().get("accessToken"));
            var user = (Map<?, ?>) session.response().get("user");
            data.put("role", user.get("role"));
            data.put("email", user.get("email"));
            return result(request, 200, data, session.refreshToken(), session.maxAgeSeconds());
        }
        return result(request, 200, ApiResponse.success(Errors.message(request, "SIGNED_IN"), session.response()), session.refreshToken(), session.maxAgeSeconds());
    }

    @PostMapping("/api/v1/auth/refresh")
    ResponseEntity<?> refresh(@CookieValue(name = COOKIE, required = false) String token, HttpServletRequest request) {
        checkOrigin(request, true);
        var session = auth.refresh(token);
        if (session == null) return result(request, 401, Errors.body(request, "SESSION_EXPIRED"), "", 0);
        return result(request, 200, ApiResponse.success(Errors.message(request, "SESSION_REFRESHED"), session.response()), session.refreshToken(), session.maxAgeSeconds());
    }

    @PostMapping("/api/v1/auth/logout")
    ResponseEntity<?> logout(@CookieValue(name = COOKIE, required = false) String token,
                             @AuthenticationPrincipal Security.Principal actor, HttpServletRequest request) {
        checkOrigin(request, true);
        auth.logout(token, actor);
        return result(request, 200, ApiResponse.success(Errors.message(request, "SIGNED_OUT")), "", 0);
    }

    private ResponseEntity<?> result(HttpServletRequest request, int status, Object body, String token, long seconds) {
        var response = ResponseEntity.status(status).cacheControl(CacheControl.noStore());
        if (token != null) response.header(HttpHeaders.SET_COOKIE, ResponseCookie.from(COOKIE, token)
                .path("/api/v1/auth").httpOnly(true).secure(origin.startsWith("https://") || request.isSecure())
                .sameSite("Strict").maxAge(Duration.ofSeconds(seconds)).build().toString());
        return response.body(body);
    }

    private void checkOrigin(HttpServletRequest request, boolean checkHeader) {
        String supplied = request.getHeader("Origin");
        if ((supplied != null && !origin.equals(supplied)) ||
                (checkHeader && !"ShadowMovies".equals(request.getHeader("X-Requested-With")))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
