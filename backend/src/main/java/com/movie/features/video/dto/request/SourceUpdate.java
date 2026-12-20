package com.movie.features.video.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import lombok.Value;

@Value
public class SourceUpdate {
    @Size(max = 80)
    String display_name;

    @Min(1)
    @Max(1000)
    Integer priority;

    Boolean enabled;
}
