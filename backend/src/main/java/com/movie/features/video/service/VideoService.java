package com.movie.features.video.service;

import com.movie.features.video.dto.request.PlaybackEvent;
import com.movie.features.video.dto.request.ProviderUpdate;
import com.movie.features.video.dto.request.SourceInput;
import com.movie.features.video.dto.request.SourceUpdate;
import com.movie.features.video.dto.request.Validate;
import com.movie.features.video.dto.response.PlaybackResponse;
import com.movie.features.video.dto.response.ProviderHealthResponse;
import com.movie.features.video.dto.response.ProviderResponse;
import com.movie.features.video.dto.response.ProviderTestResponse;
import com.movie.features.video.dto.response.SourceResponse;
import com.movie.features.video.dto.response.SourceVerificationResponse;
import com.movie.features.video.dto.response.ValidationResponse;

import java.util.List;

public interface VideoService {
    List<ProviderResponse> providers();

    ProviderResponse getProvider(long id);

    List<ProviderHealthResponse> health();

    ProviderResponse updateProvider(long id, ProviderUpdate update);

    ProviderTestResponse testProvider(long id);

    ValidationResponse validate(Validate request);

    List<SourceResponse> adminSources(long id);

    SourceResponse addSource(long id, SourceInput input);

    SourceResponse updateSource(long id, long sourceId, SourceUpdate input);

    SourceVerificationResponse verifySource(long id, long sourceId);

    SourceResponse deleteSource(long id, long sourceId);

    PlaybackResponse publicSources(long id);

    void playbackEvent(PlaybackEvent event, String clientAddress);
}
