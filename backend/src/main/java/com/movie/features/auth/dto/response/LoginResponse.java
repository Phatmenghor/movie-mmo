package com.movie.features.auth.dto.response;

import lombok.ToString;
import lombok.Value;

@Value
public class LoginResponse {
    @ToString.Exclude String accessToken;
    String tokenType;
    long expiresIn;
    UserResponse user;
}
