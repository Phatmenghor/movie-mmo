package com.resourcestorage.features.storage.service;

import java.io.IOException;

public interface ProjectStorageCleanup {
    void lockReferences();

    boolean hasReferences(String code);

    void queueProject(String code);

    void removeProjectTree(String code) throws IOException;
}
