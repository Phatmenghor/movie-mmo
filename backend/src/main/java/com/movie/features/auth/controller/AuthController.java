package com.movie.features.auth.controller;

import com.movie.features.auth.constant.AuthHttp;
import com.movie.features.auth.dto.request.Credentials;
import com.movie.features.auth.dto.response.LoginResponse;
import com.movie.features.auth.service.AuthExchangeService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.security.Security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping(AuthHttp.PATH)
@RequiredArgsConstructor
public class AuthController {
    private final AuthExchangeService exchanges;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody Credentials credentials,
            @CookieValue(AuthHttp.REFRESH_COOKIE) Optional<String> previous,
            HttpServletRequest request) {
        return exchanges.login(credentials, previous, request);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @CookieValue(AuthHttp.REFRESH_COOKIE) Optional<String> token,
            HttpServletRequest request) {
        return exchanges.refresh(token, request);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @CookieValue(AuthHttp.REFRESH_COOKIE) Optional<String> token,
            @AuthenticationPrincipal Security.Principal actor,
            HttpServletRequest request) {
        return exchanges.logout(token, Optional.ofNullable(actor), request);
    }
}
