package com.movie.features.auth.service;

import com.movie.features.auth.dto.request.Credentials;
import com.movie.features.auth.dto.response.IssuedSession;
import com.movie.shared.security.Security;

import java.util.Optional;
import java.util.UUID;

public interface AuthService {
    Optional<IssuedSession> login(Credentials credentials, Optional<String> previousRefresh);

    Optional<IssuedSession> refresh(String token);

    void logout(Optional<String> token, Optional<Security.Principal> actor);

    void revokeOther(long userId, UUID keep);

    String randomToken();
}
