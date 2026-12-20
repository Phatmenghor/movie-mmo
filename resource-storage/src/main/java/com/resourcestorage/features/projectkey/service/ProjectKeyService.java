package com.resourcestorage.features.projectkey.service;

import com.resourcestorage.features.projectkey.dto.filter.ProjectKeyFilterRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyRequest;
import com.resourcestorage.features.projectkey.dto.request.ProjectKeyUpdateRequest;
import com.resourcestorage.features.projectkey.dto.response.ProjectKey;

import java.util.List;
import java.util.UUID;

public interface ProjectKeyService {
    List<ProjectKey> list(ProjectKeyFilterRequest filter);

    ProjectKey getById(UUID id);

    ProjectKey create(ProjectKeyRequest request);

    ProjectKey update(UUID id, ProjectKeyUpdateRequest request);

    ProjectKey delete(UUID id);
}
