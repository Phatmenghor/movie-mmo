package com.movie.features.auth.component;

import com.movie.features.auth.constant.AuthHttp;
import com.movie.features.auth.dto.response.IssuedSession;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class RefreshCookie {
    private final AuthRequestPolicy policy;

    public ResponseCookie issue(HttpServletRequest request, IssuedSession session) {
        return make(
                request, session.getRefreshToken(), Duration.ofSeconds(session.getMaxAgeSeconds()));
    }

    public ResponseCookie clear(HttpServletRequest request) {
        return make(request, "", Duration.ZERO);
    }

    private ResponseCookie make(HttpServletRequest request, String value, Duration age) {
        return ResponseCookie.from(AuthHttp.REFRESH_COOKIE, value)
                .path(AuthHttp.PATH)
                .httpOnly(true)
                .secure(policy.secureCookie(request))
                .sameSite("Strict")
                .maxAge(age)
                .build();
    }
}
