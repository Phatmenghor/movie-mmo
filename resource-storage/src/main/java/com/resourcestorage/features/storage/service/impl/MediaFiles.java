package com.resourcestorage.features.storage.service.impl;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.shared.constant.MediaNames;

import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;

@Component
public class MediaFiles {
    private final Path root;

    public MediaFiles(MediaProperties config) {
        this.root = config.getRoot().toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public FileSystemResource resource(String key) throws IOException {
        Path path = resolve(key);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new java.nio.file.NoSuchFileException(key);
        return new FileSystemResource(path);
    }

    public void write(String key, byte[] data) throws IOException {
        Path path = resolve(key);
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), ".upload-", ".part");
        try {
            Files.write(temp, data);
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public void remove(String key) throws IOException {
        Files.deleteIfExists(resolve(key));
    }

    public void removeProjectTree(String project) throws IOException {
        if (!project.matches(MediaNames.PROJECT_CODE))
            throw new IOException("Invalid project code");
        // Historic project codes can coincide with the legacy directory names.
        // Their indexed files are handled individually by the cleanup queue.
        if (MediaNames.reservedProjectCode(project)) return;
        Path directory = resolve(project);
        if (Files.notExists(directory, LinkOption.NOFOLLOW_LINKS)) return;
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS))
            throw new IOException("Invalid project directory");
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
                Files.deleteIfExists(path);
        }
    }

    private Path resolve(String key) throws IOException {
        Path path = root.resolve(key).normalize();
        if (path.equals(root) || !path.startsWith(root))
            throw new IOException("Invalid media path");
        Path current = root;
        for (Path part : root.relativize(path)) {
            current = current.resolve(part);
            if (Files.isSymbolicLink(current)) throw new IOException("Invalid media path");
        }
        return path;
    }
}
