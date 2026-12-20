package com.movie.features.video.dto.response;

import lombok.Value;

@Value
public class SourceVerificationResponse {
    Boolean verified;
    String message;
    Integer duration_seconds;
    String title;
    SourceResponse source;
}
