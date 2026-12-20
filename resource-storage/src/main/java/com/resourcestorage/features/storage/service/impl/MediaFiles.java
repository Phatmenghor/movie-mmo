package com.resourcestorage.features.storage.service.impl;

import com.resourcestorage.config.MediaProperties;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Component
public class MediaFiles {
    private final Path root;

    public MediaFiles(MediaProperties config) {
        this.root = config.getRoot().toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    public byte[] read(String key) throws IOException {
        Path path = resolve(key);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new NoSuchFileException(key);
        return Files.readAllBytes(path);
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
