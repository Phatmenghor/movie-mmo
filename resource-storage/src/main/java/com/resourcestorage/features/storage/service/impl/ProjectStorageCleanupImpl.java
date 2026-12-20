package com.resourcestorage.features.storage.service.impl;

import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.repository.MediaCleanupRepository;
import com.resourcestorage.features.storage.service.ProjectStorageCleanup;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ProjectStorageCleanupImpl implements ProjectStorageCleanup {
    private final MediaCleanupRepository cleanup;
    private final MediaAssetRepository assets;
    private final MediaFiles files;

    public void lockReferences() {
        cleanup.lockReferences();
    }

    public boolean hasReferences(String code) {
        return assets.projectReferenced(code);
    }

    public void queueProject(String code) {
        cleanup.queueProject(code);
    }

    public void removeProjectTree(String code) throws IOException {
        files.removeProjectTree(code);
    }
}
