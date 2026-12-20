package com.movie.features.video.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class Validate {
    @NotBlank
    @Size(max = 20)
    String provider;

    @NotBlank
    @Size(max = 2048)
    String url;

    Boolean check;
}
