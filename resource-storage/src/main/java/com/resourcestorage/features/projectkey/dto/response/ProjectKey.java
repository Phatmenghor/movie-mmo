package com.resourcestorage.features.projectkey.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.ToString;
import lombok.Value;

import java.util.UUID;

@Value
public class ProjectKey {
    String code;
    UUID projectId;
    UUID keyId;
    @ToString.Exclude String key;
    Project projectDetails;

    @JsonProperty("project")
    public String project() {
        return code;
    }

    @Override
    public String toString() {
        return "ProjectKey[code=" + code + ", keyId=" + keyId + "]";
    }
}
