package com.movie.features.auth.dto;

public final class AuthDtos {
    private AuthDtos() {}

    public record Credentials(String email, String password) {}
}
