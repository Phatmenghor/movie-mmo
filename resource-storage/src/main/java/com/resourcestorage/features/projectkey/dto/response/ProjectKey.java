package com.resourcestorage.features.projectkey.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.ToString;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
public class ProjectKey {
    UUID id;
    String code;
    String name;
    String status;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @ToString.Exclude
    String projectKey;

    Instant createdAt;
}
