package com.movie.features.video.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import lombok.Value;

@Value
public class PlaybackEvent {
    @NotNull @Positive Long movie_id;
    @Positive Long source_id;

    @NotBlank
    @Pattern(regexp = "ready|playing|error|failover|unavailable")
    String event_type;

    @Pattern(regexp = "[a-z_]{1,40}")
    String error_code;
}
