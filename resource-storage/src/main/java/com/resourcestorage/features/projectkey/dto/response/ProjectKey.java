package com.resourcestorage.features.projectkey.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public record ProjectKey(String code, UUID projectId, UUID keyId, String key, Project projectDetails) {
    @JsonProperty("project")
    public String project() { return code; }

    @Override
    public String toString() { return "ProjectKey[code=" + code + ", keyId=" + keyId + "]"; }
}
