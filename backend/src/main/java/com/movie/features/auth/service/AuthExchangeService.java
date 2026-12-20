package com.movie.features.auth.service;

import com.movie.features.auth.dto.request.Credentials;
import com.movie.features.auth.dto.response.LoginResponse;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.security.Security;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;

import java.util.Optional;

public interface AuthExchangeService {
    ResponseEntity<ApiResponse<LoginResponse>> login(
            Credentials credentials, Optional<String> previous, HttpServletRequest request);

    ResponseEntity<ApiResponse<LoginResponse>> refresh(
            Optional<String> token, HttpServletRequest request);

    ResponseEntity<ApiResponse<Void>> logout(
            Optional<String> token, Optional<Security.Principal> actor, HttpServletRequest request);
}
