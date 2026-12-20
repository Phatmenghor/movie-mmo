package com.movie.features.auth.dto.request;

import jakarta.validation.constraints.Size;

import lombok.ToString;
import lombok.Value;

@Value
public class Credentials {
    @Size(max = 254)
    String email;

    @Size(max = 72)
    @ToString.Exclude
    String password;
}
