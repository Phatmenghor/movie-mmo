package com.movie.features.media.service;

import com.movie.shared.dto.PaginationResponse;
import java.io.IOException;
import java.util.Map;
import com.movie.features.media.dto.MediaDtos.*;

public interface MediaService {
    PaginationResponse<AssetResponse> mediaAssets(AssetFilter filter) throws IOException;
    StorageResponse storage() throws IOException;
    String asset(String value, String category);
    void lock();
    void queueReplaced(Map<String, Object> previous, Map<String, Object> current, String... fields);
}
