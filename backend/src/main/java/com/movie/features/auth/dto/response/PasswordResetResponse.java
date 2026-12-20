package com.movie.features.auth.dto.response;

import lombok.ToString;
import lombok.Value;

@Value
public class PasswordResetResponse {
    @ToString.Exclude String defaultPassword;
}
