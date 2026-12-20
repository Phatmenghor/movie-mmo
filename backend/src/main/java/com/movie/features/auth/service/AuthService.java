package com.movie.features.auth.service;

import com.movie.Security;
import com.movie.features.auth.dto.AuthDtos.LoginResponse;
import java.util.UUID;

public interface AuthService {
    record Session(LoginResponse response, String refreshToken, long maxAgeSeconds) {}

    Session login(String email, String password, String previousRefresh);
    Session refresh(String token);
    void logout(String token, Security.Principal actor);
    void revokeOther(long userId, UUID keep);
    String randomToken();
}
