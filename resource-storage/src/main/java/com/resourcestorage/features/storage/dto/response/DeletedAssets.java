package com.resourcestorage.features.storage.dto.response;

import lombok.Value;

import java.util.List;

@Value
public class DeletedAssets {
    int queued; // Existing response field for the number of deleted assets.
    List<AssetResponse> items;
}
