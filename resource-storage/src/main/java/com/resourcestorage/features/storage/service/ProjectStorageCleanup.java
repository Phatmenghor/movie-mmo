package com.resourcestorage.features.storage.service;

import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.repository.MediaCleanupRepository;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ProjectStorageCleanup {
    private final MediaCleanupRepository cleanup;
    private final MediaAssetRepository assets;
    private final MediaFiles files;

    public void lockReferences() { cleanup.lockReferences(); }

    public boolean hasReferences(String code) { return assets.projectReferenced(code); }

    public void queueProject(String code) { cleanup.queueProject(code); }

    public void removeProjectTree(String code) throws IOException { files.removeProjectTree(code); }
}
