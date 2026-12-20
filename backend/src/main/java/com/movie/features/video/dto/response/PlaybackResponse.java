package com.movie.features.video.dto.response;

import lombok.Value;

import java.util.List;

@Value
public class PlaybackResponse {
    PlaybackConfig config;
    List<PlaybackSource> sources;
}
