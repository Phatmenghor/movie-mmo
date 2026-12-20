package com.movie.features.video.dto.response;

import java.util.List;

public record PlaybackResponse(PlaybackConfig config, List<PlaybackSource> sources) {}
