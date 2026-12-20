package com.movie.features.video.dto.response;

import lombok.Value;

@Value
public class PlaybackSource {
    long id;
    String provider;
    String display_name;
    String embed_url;
    String external_video_id;
    int priority;
    Integer duration_seconds;
    String health;
}
