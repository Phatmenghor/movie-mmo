package com.movie.features.video.service;

import com.movie.features.video.dto.VideoDtos.*;
import java.util.List;

public interface VideoService {
    List<ProviderResponse> providers();
    List<ProviderHealthResponse> health();
    ProviderResponse updateProvider(long id, ProviderUpdate update);
    ProviderTestResponse testProvider(long id);
    ValidationResponse validate(Validate request);
    List<SourceResponse> adminSources(long id);
    SourceResponse addSource(long id, SourceInput input);
    SourceResponse updateSource(long id, long sourceId, SourceUpdate input);
    SourceVerificationResponse verifySource(long id, long sourceId);
    void deleteSource(long id, long sourceId);
    PlaybackResponse publicSources(long id);
    void playbackEvent(PlaybackEvent event, String clientAddress);
}
