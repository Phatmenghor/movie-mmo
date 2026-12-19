package com.movie.features.video.service;

import com.movie.features.video.dto.VideoDtos.*;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** Dailymotion, Rumble and PeerTube: provider configuration, per-movie sources, health and playback events. */
public interface VideoService {
    List<Map<String, Object>> providers();
    List<Map<String, Object>> health();
    Map<String, Object> updateProvider(long id, ProviderUpdate update);
    Map<String, Object> testProvider(long id);
    Map<String, Object> validate(Validate request);
    List<Map<String, Object>> adminSources(long id);
    Map<String, Object> addSource(long id, SourceInput input);
    Map<String, Object> updateSource(long id, long sourceId, SourceInput input);
    Map<String, Object> verifySource(long id, long sourceId);
    void deleteSource(long id, long sourceId);
    JsonNode publicSources(long id);
    void playbackEvent(PlaybackEvent event, HttpServletRequest request);
}
