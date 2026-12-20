package com.resourcestorage.features.storage.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.features.projectkey.service.MediaProjectAccess;
import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.CategoryMetrics;
import com.resourcestorage.features.storage.dto.response.DeletionQueued;
import com.resourcestorage.features.storage.dto.response.StorageMetrics;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.features.storage.dto.response.StoredImageResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.enums.StorageMode;
import com.resourcestorage.features.storage.enums.Variant;
import com.resourcestorage.features.storage.enums.VariantMode;
import com.resourcestorage.features.storage.mapper.MediaMapper;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.features.storage.model.MediaVariant;
import com.resourcestorage.features.storage.model.MediaVariantId;
import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.repository.MediaCleanupRepository;
import com.resourcestorage.features.storage.repository.MediaFileCleanupRepository;
import com.resourcestorage.features.storage.repository.MediaPayloadRepository;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.features.storage.specification.MediaAssetSpecification;
import com.resourcestorage.shared.constant.HttpErrorCode;
import com.resourcestorage.shared.constant.MediaNames;
import com.resourcestorage.shared.dto.PaginationResponse;
import com.resourcestorage.shared.error.ApiException;
import com.resourcestorage.shared.mapper.PaginationMapper;
import com.resourcestorage.shared.pagination.PaginationUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class MediaServiceImpl implements MediaService {
    private static final Pattern LEGACY =
            Pattern.compile(
                    "/media/(?:images/("
                            + MediaNames.CATEGORY
                            + ")/("
                            + MediaNames.UUID
                            + ")|photos/("
                            + MediaNames.UUID
                            + ")\\.(?:png|jpg|webp))");
    private static final Pattern MODERN =
            Pattern.compile(
                    "/media/files/("
                            + MediaNames.PROJECT_CODE
                            + ")/(\\d{4}-\\d{2})/("
                            + MediaNames.CATEGORY
                            + ")/("
                            + MediaNames.UUID
                            + ")");
    private static final Map<String, String> SORT =
            Map.of("path", "path", "size", "decodedBytes", "modified", "createdAt");
    private final MediaProjectAccess projects;
    private final MediaCleanupRepository cleanup;
    private final MediaFileCleanupRepository fileCleanup;
    private final MediaAssetRepository assets;
    private final MediaPayloadRepository payloads;
    private final MediaProperties config;
    private final MediaFiles files;
    private final ImageProcessor processor;
    private final MediaMapper mapper;
    private final PaginationMapper pagination;
    private final ObjectMapper json;

    @Override
    @Transactional
    public UploadResponse upload(String project, UploadImage request) {
        projects.lockActive(project);
        return store(project, request.getFile(), request.getCategory(), request.getVariants());
    }

    @Override
    @Transactional
    public List<UploadResponse> uploadAll(String project, UploadImages request) {
        var incoming = request.getFiles();
        if (incoming.size() > config.getMaxBatch()) {
            String message = "Upload at most " + config.getMaxBatch() + " images at a time";
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    HttpErrorCode.VALIDATION_FAILED,
                    message,
                    Map.of("files", message));
        }
        projects.lockActive(project);
        return incoming.stream()
                .map(file -> store(project, file, request.getCategory(), request.getVariants()))
                .toList();
    }

    private UploadResponse store(
            String project, MultipartFile file, String category, VariantMode mode) {
        var variants = processor.encode(file, mode);
        var largest = variants.getLast();
        UUID id = UUID.randomUUID();
        Instant created = Instant.now();
        String month = YearMonth.from(created.atZone(ZoneOffset.UTC)).toString();
        String prefix = project + "/" + month + "/" + category + "/" + id;
        String filename =
                Objects.toString(file.getOriginalFilename(), "image")
                        .replaceAll("[^\\p{L}\\p{N}. _-]", "_");
        if (filename.length() > 200) filename = filename.substring(0, 200);
        var asset =
                new MediaAsset(
                        id,
                        project,
                        category,
                        filename,
                        "/media/files/" + prefix,
                        month,
                        largest.getWidth(),
                        largest.getHeight(),
                        largest.getData().length,
                        digest(largest.getData()),
                        created);
        assets.saveAndFlush(asset);
        for (var variant : variants) {
            byte[] data = variant.getData();
            String key = null;
            if (config.getStorage() == StorageMode.FILE) {
                key = prefix + "-" + variant.getSize().name().toLowerCase(Locale.ROOT) + ".jpg";
                try {
                    files.write(key, data);
                    removeOnRollback(key);
                } catch (IOException error) {
                    throw storageError(error);
                }
            }
            payloads.save(
                    new MediaVariant(
                            new MediaVariantId(id, variant.getSize()),
                            variant.getWidth(),
                            variant.getHeight(),
                            data.length,
                            digest(data),
                            key,
                            key == null ? data : null));
        }
        return mapper.toUpload(asset, variants.size() == 2);
    }

    private void removeOnRollback(String key) {
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status != STATUS_COMMITTED) {
                            try {
                                files.remove(key);
                            } catch (IOException error) {
                                log.warn("Media rollback cleanup failed");
                            }
                        }
                    }
                });
    }

    @Override
    @Transactional(readOnly = true)
    public StoredImageResponse read(ImageReadRequest request) {
        String path = request.getPath();
        Variant variant = request.getVariant();
        var modern = MODERN.matcher(path);
        if (modern.matches()) {
            UUID id = UUID.fromString(modern.group(4));
            var asset =
                    assets.findById(id)
                            .filter(found -> found.getPath().equals(path))
                            .orElseThrow(MediaServiceImpl::missing);
            var entries = payloads.descriptors(id);
            var payload =
                    entries.stream()
                            .filter(entry -> entry.getSize() == variant)
                            .findFirst()
                            .orElseGet(
                                    () ->
                                            entries.stream()
                                                    .findFirst()
                                                    .orElseThrow(MediaServiceImpl::missing));
            try {
                var resource =
                        payload.getFileKey() == null
                                ? new ByteArrayResource(payloads.bytes(id, payload.getSize()))
                                : files.resource(payload.getFileKey());
                return new StoredImageResponse(
                        asset.getContentType(), payload.getBytes(), payload.getEtag(), resource);
            } catch (java.nio.file.NoSuchFileException error) {
                throw missing();
            } catch (IOException error) {
                throw storageError(error);
            }
        }
        var legacy = LEGACY.matcher(path);
        if (!legacy.matches()) throw missing();
        String category = legacy.group(1) == null ? "general" : legacy.group(1);
        UUID id = UUID.fromString(legacy.group(2) == null ? legacy.group(3) : legacy.group(2));
        try {
            var metadata = legacyMetadata(id);
            if (!category.equals(metadata.path("category").asText())
                    || !"active".equals(metadata.path("status").asText())) throw missing();
            try (var input = files.resource(legacyFile(category, id)).getInputStream()) {
                byte[] decoded = Base64.getDecoder().wrap(input).readAllBytes();
                return new StoredImageResponse(
                        metadata.path("content_type").asText(),
                        decoded.length,
                        metadata.path("sha256").asText(),
                        new ByteArrayResource(decoded));
            }
        } catch (java.nio.file.NoSuchFileException error) {
            throw missing();
        } catch (IOException error) {
            throw storageError(error);
        }
    }

    @Override
    public PaginationResponse<AssetResponse> mediaAssets(String project, AssetFilter filter) {
        var page =
                assets.findAll(
                        MediaAssetSpecification.filter(project, filter),
                        PaginationUtils.createPageable(filter, SORT, "createdAt", "id"));
        return pagination.toPaginationResponse(page.map(mapper::toResponse));
    }

    @Override
    public StorageResponse storage(String project) {
        var images = new LinkedHashMap<String, CategoryMetrics>();
        assets.measure(project)
                .forEach(
                        row ->
                                images.put(
                                        row.getCategory(),
                                        new CategoryMetrics(row.getBytes(), row.getCount())));
        long free = 0;
        long total = 0;
        try {
            if (Files.exists(files.root())) {
                var disk = Files.getFileStore(files.root());
                free = disk.getUsableSpace();
                total = disk.getTotalSpace();
            }
        } catch (IOException error) {
            throw storageError(error);
        }
        return new StorageResponse(
                new StorageMetrics(
                        images,
                        images.values().stream().mapToLong(CategoryMetrics::getCount).sum(),
                        config.getStorage().name().toLowerCase(Locale.ROOT),
                        free,
                        total),
                cleanup.count() + fileCleanup.count());
    }

    @Override
    @Transactional
    public AssetResponse delete(String project, UUID id) {
        lock();
        var asset =
                assets.findById(id)
                        .filter(found -> found.getProject().equals(project))
                        .orElseThrow(MediaServiceImpl::missing);
        if (referenced(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Image is still in use");
        queue(asset.getPath());
        return mapper.toResponse(asset);
    }

    @Override
    @Transactional
    public DeletionQueued deleteProject(String project) {
        lock();
        return new DeletionQueued(
                cleanup.queueProjectAssets(project).stream().map(mapper::toResponse).toList());
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void cleanMedia() {
        lock();
        for (String path : cleanup.ready()) {
            UUID id = idOf(path);
            if (id != null && !referenced(id)) {
                var asset = assets.findById(id);
                if (asset.isPresent()) {
                    var row = asset.get();
                    payloads.descriptors(id).stream()
                            .map(MediaPayloadRepository.Descriptor::getFileKey)
                            .filter(Objects::nonNull)
                            .forEach(fileCleanup::queue);
                    if (row.getStorageMonth() == null) {
                        fileCleanup.queue(legacyFile(row.getCategory(), id));
                        fileCleanup.queue("metadata/" + id + ".json");
                    }
                    assets.delete(row);
                }
            }
            cleanup.deleteById(path);
        }
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void removeFiles() {
        for (String key : fileCleanup.lockBatch()) {
            try {
                files.remove(key);
                fileCleanup.deleteById(key);
            } catch (IOException error) {
                log.warn("Media file cleanup will retry");
            }
        }
    }

    @org.springframework.beans.factory.annotation.Value("${STORAGE_SWEEP_MOVIE_ORPHANS:false}")
    private boolean movieReferenceCleanup;

    @Scheduled(initialDelay = 120000, fixedDelay = 3600000)
    @Transactional
    public void sweepOrphans() {
        if (!movieReferenceCleanup) return;
        lock();
        cleanup.queueAbandoned(config.getProject());
    }

    @Scheduled(initialDelay = 5000)
    public void indexLegacy() {
        var folder = files.root().resolve("metadata");
        if (!Files.isDirectory(folder, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return;
        try (var entries = Files.list(folder)) {
            for (var file : entries.toList()) {
                String name = file.getFileName().toString();
                if (!name.matches(MediaNames.UUID + "[.]json")) continue;
                try {
                    indexMetadata(UUID.fromString(name.substring(0, 36)));
                } catch (IOException error) {
                    log.warn("Legacy media could not be indexed");
                }
            }
        } catch (IOException error) {
            log.warn("Legacy media scan will retry");
        }
    }

    private void indexMetadata(UUID id) throws IOException {
        var metadata = legacyMetadata(id);
        String category = metadata.path("category").asText();
        if (!category.matches(MediaNames.CATEGORY)
                || !"active".equals(metadata.path("status").asText())
                || !List.of("image/jpeg", "image/png", "image/webp")
                        .contains(metadata.path("content_type").asText())
                || metadata.path("decoded_size_bytes").asLong() < 1) return;
        files.resource(legacyFile(category, id));
        assets.indexLegacy(
                id,
                "/media/images/" + category + "/" + id,
                metadata.path("content_type").asText(),
                metadata.path("decoded_size_bytes").asLong(),
                metadata.path("sha256").asText(),
                config.getProject(),
                category,
                metadata.path("original_filename").asText(),
                metadata.path("width").asInt(),
                metadata.path("height").asInt(),
                "metadata/" + id + ".json");
    }

    private void queue(String path) {
        cleanup.queue(path);
    }

    private void lock() {
        cleanup.lockReferences();
    }

    private boolean referenced(UUID id) {
        return assets.referenced(id);
    }

    @Override
    public String asset(String project, String value, String category) {
        if (value == null || value.isBlank()) return null;
        if (!projects.isActive(project)) throw missing();
        final String path;
        try {
            path = URI.create(value.strip()).getPath();
        } catch (IllegalArgumentException error) {
            throw badPath();
        }
        if (path == null || !path.startsWith("/media/")) throw badPath();
        var modern = MODERN.matcher(path);
        if (modern.matches()
                && modern.group(1).equals(project)
                && allowedCategory(category, modern.group(3))
                && assets.findById(UUID.fromString(modern.group(4)))
                        .filter(row -> row.getPath().equals(path))
                        .isPresent()) return path;
        var legacy = LEGACY.matcher(path);
        if (legacy.matches()
                && config.getProject().equals(project)
                && allowedCategory(
                        category, legacy.group(1) == null ? "general" : legacy.group(1))) {
            try {
                indexMetadata(idOf(path));
                if (assets.existsById(idOf(path))) return path;
            } catch (IOException error) {
                throw badPath();
            }
        }
        throw badPath();
    }

    private static boolean allowedCategory(String required, String actual) {
        return required.equals(actual) || "general".equals(actual);
    }

    private com.fasterxml.jackson.databind.JsonNode legacyMetadata(UUID id) throws IOException {
        try (var input = files.resource("metadata/" + id + ".json").getInputStream()) {
            return json.readTree(input);
        }
    }

    private static String legacyFile(String category, UUID id) {
        return "images/" + category + "/" + id + ".b64";
    }

    private static UUID idOf(String path) {
        var modern = MODERN.matcher(path);
        if (modern.matches()) return UUID.fromString(modern.group(4));
        var legacy = LEGACY.matcher(path);
        return legacy.matches()
                ? UUID.fromString(legacy.group(2) == null ? legacy.group(3) : legacy.group(2))
                : null;
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of()
                    .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Image not found");
    }

    private static ResponseStatusException badPath() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image path");
    }

    private static ResponseStatusException storageError(IOException error) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Image storage unavailable", error);
    }
}
