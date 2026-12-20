package com.resourcestorage.features.projectkey.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

public record Project(UUID id, String code, Instant createdAt, UUID keyId, Instant deletionRequestedAt, boolean deploymentManaged) {
    @JsonProperty("keyActive")
    public boolean keyActive() { return keyId != null && deletionRequestedAt == null; }
}
