package com.movie.features.auth.dto.response;


public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
