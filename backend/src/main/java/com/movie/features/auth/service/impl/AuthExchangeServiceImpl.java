package com.movie.features.auth.service.impl;

import com.movie.exception.ApiException;
import com.movie.exception.Errors;
import com.movie.exception.ExpiredSessionException;
import com.movie.features.auth.dto.request.Credentials;
import com.movie.features.auth.dto.response.IssuedSession;
import com.movie.features.auth.dto.response.LoginResponse;
import com.movie.features.auth.service.AuthExchangeService;
import com.movie.features.auth.service.AuthService;
import com.movie.security.Security;
import com.movie.shared.component.AuthRequestPolicy;
import com.movie.shared.component.RefreshCookie;
import com.movie.shared.constant.AuthHttp;
import com.movie.shared.dto.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthExchangeServiceImpl implements AuthExchangeService {
    private final AuthService auth;
    private final AuthRequestPolicy policy;
    private final RefreshCookie cookies;

    public ResponseEntity<ApiResponse<LoginResponse>> login(
            Credentials credentials, Optional<String> previous, HttpServletRequest request) {
        policy.checkOrigin(request);
        policy.checkLoginLimit(request);
        var session =
                auth.login(credentials, previous)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                HttpStatus.UNAUTHORIZED,
                                                AuthHttp.INVALID_CREDENTIALS,
                                                Errors.message(
                                                        request, AuthHttp.INVALID_CREDENTIALS),
                                                Map.of()));
        return sessionResponse(request, session, AuthHttp.SIGNED_IN);
    }

    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            Optional<String> token, HttpServletRequest request) {
        policy.checkOrigin(request);
        var session =
                token.flatMap(auth::refresh)
                        .orElseThrow(() -> new ExpiredSessionException(cookies.clear(request)));
        return sessionResponse(request, session, AuthHttp.SESSION_REFRESHED);
    }

    public ResponseEntity<ApiResponse<Void>> logout(
            Optional<String> token,
            Optional<Security.Principal> actor,
            HttpServletRequest request) {
        policy.checkOrigin(request);
        auth.logout(token, actor);
        return response(
                ApiResponse.success(Errors.message(request, AuthHttp.SIGNED_OUT)),
                cookies.clear(request));
    }

    private ResponseEntity<ApiResponse<LoginResponse>> sessionResponse(
            HttpServletRequest request, IssuedSession session, String messageCode) {
        return response(
                ApiResponse.success(Errors.message(request, messageCode), session.getResponse()),
                cookies.issue(request, session));
    }

    private static <T> ResponseEntity<ApiResponse<T>> response(
            ApiResponse<T> body, ResponseCookie cookie) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(body);
    }
}
