package com.movie.features.catalog.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class Ad {
    @NotBlank
    @Size(max = 150)
    String title;

    @NotBlank
    @Size(max = 100)
    String slot_id;

    @NotBlank
    @Pattern(regexp = "header|sidebar|inline")
    String placement;

    @Size(max = 2048)
    String banner;

    @Size(max = 2048)
    String script_url;

    @Size(max = 2048)
    String target_url;

    boolean enabled;

    @Size(max = 150)
    String title_km;
}
