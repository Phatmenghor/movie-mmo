package com.resourcestorage.features.storage.dto.response;

import java.util.List;

public record DeletionQueued(int queued, List<AssetResponse> items) {
    public DeletionQueued(List<AssetResponse> items) {
        this(items.size(), List.copyOf(items));
    }
}
