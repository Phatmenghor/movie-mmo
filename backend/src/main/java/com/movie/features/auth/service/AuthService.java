package com.movie.features.auth.service;

import com.movie.Security;
import java.util.Map;
import java.util.UUID;

public interface AuthService {
    record Session(Map<String, Object> response, String refreshToken, long maxAgeSeconds) {}

    Session login(String email, String password, String previousRefresh);
    Session refresh(String token);
    void logout(String token, Security.Principal actor);
    void revokeOther(long userId, UUID keep);
    String randomToken();
}
