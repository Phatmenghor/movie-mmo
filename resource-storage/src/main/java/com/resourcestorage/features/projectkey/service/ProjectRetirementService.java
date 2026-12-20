package com.resourcestorage.features.projectkey.service;

import com.resourcestorage.features.projectkey.dto.response.Project;

public interface ProjectRetirementService {
    Project retire(String code);
}
