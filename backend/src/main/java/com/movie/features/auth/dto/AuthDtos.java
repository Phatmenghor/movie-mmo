package com.movie.features.auth.dto;

import com.movie.features.auth.dto.UserDtos.UserResponse;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}
    public record Credentials(@Size(max = 254) String email, @Size(max = 72) String password) {}
    public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
}
