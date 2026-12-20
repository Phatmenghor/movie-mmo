package com.movie.features.auth.dto.response;

import lombok.ToString;
import lombok.Value;

@Value
public class IssuedSession {
    LoginResponse response;
    @ToString.Exclude String refreshToken;
    long maxAgeSeconds;
}
