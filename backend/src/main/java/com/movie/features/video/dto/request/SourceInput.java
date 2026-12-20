package com.movie.features.video.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class SourceInput {
    @NotBlank
    @Size(max = 20)
    String provider;

    @NotBlank
    @Size(max = 2048)
    String url;

    @Size(max = 80)
    String display_name;

    @Min(1)
    @Max(1000)
    Integer priority;

    Boolean enabled;
}
