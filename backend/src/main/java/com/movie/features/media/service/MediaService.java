package com.movie.features.media.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Map;

public interface MediaService {
    JsonNode mediaAssets() throws IOException;
    Map<String, Object> storage() throws IOException;
    String asset(String value, String category);
    void lock();
    void queueReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields);
}
