package com.movie.features.video.dto.response;

import lombok.Value;

@Value
public class Capabilities {
    boolean url_validation;
    boolean official_embed;
    boolean manual_upload;
    boolean api_upload;
    boolean remote_verification;
    String player_events;
    boolean seek_resume;
}
