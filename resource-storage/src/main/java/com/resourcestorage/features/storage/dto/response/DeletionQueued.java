package com.resourcestorage.features.storage.dto.response;

import lombok.AllArgsConstructor;
import lombok.Value;

import java.util.List;

@Value
@AllArgsConstructor
public class DeletionQueued {
    int queued;
    List<AssetResponse> items;

    public DeletionQueued(List<AssetResponse> items) {
        this(items.size(), List.copyOf(items));
    }
}
