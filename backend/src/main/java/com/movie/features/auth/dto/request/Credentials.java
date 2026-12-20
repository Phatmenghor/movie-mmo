package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Size;

public record Credentials(@Size(max = 254) String email, @Size(max = 72) String password) {}
