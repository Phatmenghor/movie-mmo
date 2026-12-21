package com.resourcestorage;

import static org.junit.jupiter.api.Assertions.*;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.features.projectkey.model.ProjectKeyEntity;
import com.resourcestorage.features.projectkey.repository.ProjectKeyRepository;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.mapper.MediaMapper;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.features.storage.model.MediaAssetData;
import com.resourcestorage.features.storage.repository.MediaAssetDataRepository;
import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.service.impl.ImageProcessor;
import com.resourcestorage.features.storage.service.impl.MediaFiles;
import com.resourcestorage.features.storage.service.impl.MediaServiceImpl;
import com.resourcestorage.shared.component.ProjectKeyGenerator;
import com.resourcestorage.shared.component.ProjectKeyGuard;
import com.resourcestorage.shared.domain.StringTrimEntityListener;
import com.resourcestorage.shared.enums.ImageSize;
import com.resourcestorage.shared.enums.StorageMode;
import com.resourcestorage.shared.enums.VariantMode;
import com.resourcestorage.shared.mapper.PaginationMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;

class MediaServiceTest {
    private static final String PROJECT = "movie";

    @TempDir Path root;

    private final Map<UUID, MediaAsset> saved = new LinkedHashMap<>();
    private final Map<UUID, MediaAssetData> payloads = new LinkedHashMap<>();
    private int projectChecks;

    @Test
    void storesAndReadsOneBase64Jpeg() throws IOException {
        var media = service(StorageMode.DATABASE);
        var uploaded = media.upload(PROJECT, new UploadImage(png(), VariantMode.SMALL));
        var asset = saved.get(uploaded.getId());
        assertEquals(1, projectChecks);
        assertNull(asset.getFileKey());
        assertEquals(uploaded.getPath(), uploaded.getSmallUrl());
        assertEquals(uploaded.getPath(), uploaded.getLargeUrl());

        var data = payloads.get(asset.getId());
        String base64 = data.getBase64Data();
        assertFalse(base64.contains("\n"));
        var stored = media.read(new ImageReadRequest(asset.getPath(), ImageSize.MEDIUM));
        byte[] bytes = stored.getResource().getContentAsByteArray();
        assertArrayEquals(Base64.getDecoder().decode(base64), bytes);
        assertEquals("image/jpeg", stored.getContentType());
        assertEquals(asset.getId(), stored.getAssetId());
        assertEquals(bytes.length, stored.getLength());
        assertEquals(bytes.length, asset.getBytes());
        var image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertEquals(320, image.getWidth());
        assertEquals(160, image.getHeight());
        assertEquals(320, uploaded.getSmallWidth());
        assertEquals(160, uploaded.getSmallHeight());
        assertNull(uploaded.getMediumWidth());
        assertNull(uploaded.getOriginalWidth());
        try (var files = Files.list(root)) {
            assertEquals(0, files.count());
        }

        data.setBase64Data(" " + base64 + " ");
        new StringTrimEntityListener().trimStringFields(data);
        assertEquals(" " + base64 + " ", data.getBase64Data());
        payloads.remove(asset.getId());
        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        media.read(
                                                new ImageReadRequest(
                                                        asset.getPath(), ImageSize.MEDIUM)))
                        .getStatusCode());
    }

    @Test
    void storesBatchInProjectFoldersAndSoftDeletesAssets() throws IOException {
        var media = service(StorageMode.FILESYSTEM);
        TransactionSynchronizationManager.initSynchronization();
        try {
            var input = png(2000, 320);
            var uploaded = media.uploadAll(PROJECT, new UploadImages(List.of(input, input)));
            assertEquals(1, projectChecks);
            assertEquals(2, uploaded.size());
            var first = saved.get(uploaded.getFirst().getId());
            var second = saved.get(uploaded.getLast().getId());
            var month = YearMonth.from(first.getCreatedAt().atZone(ZoneOffset.UTC));
            String key = PROJECT + "/" + month + "/" + first.getId() + ".jpg";
            assertEquals(key, first.getFileKey());
            assertEquals("/media/" + key.substring(0, key.length() - 4), first.getPath());
            assertEquals(2, payloads.size());

            Path file = root.resolve(key);
            var request = new ImageReadRequest(first.getPath(), ImageSize.SMALL);
            var medium = media.read(new ImageReadRequest(first.getPath(), ImageSize.MEDIUM));
            assertArrayEquals(
                    Files.readAllBytes(file), medium.getResource().getContentAsByteArray());
            var small = media.read(request);
            assertEquals(320, ImageIO.read(small.getResource().getInputStream()).getWidth());
            var largeImage = ImageIO.read(medium.getResource().getInputStream());
            assertEquals(1600, largeImage.getWidth());
            assertEquals(256, largeImage.getHeight());
            assertEquals(320, first.getSmallWidth());
            assertEquals(51, first.getSmallHeight());
            assertEquals(1600, first.getMediumWidth());
            assertEquals(256, first.getMediumHeight());
            assertEquals(2000, first.getOriginalWidth());
            assertEquals(320, first.getOriginalHeight());
            var original = media.read(new ImageReadRequest(first.getPath(), ImageSize.ORIGINAL));
            assertEquals("image/png", original.getContentType());
            assertEquals(small.getLength(), first.getSmallBytes());
            assertEquals(medium.getLength(), first.getMediumBytes());
            assertEquals(original.getLength(), first.getOriginalBytes());
            assertArrayEquals(input.getBytes(), original.getResource().getContentAsByteArray());

            assertEquals(first.getId(), media.delete(PROJECT, first.getId()).getId());
            assertTrue(first.getIsDeleted());
            assertTrue(Files.isRegularFile(file));
            assertEquals(
                    HttpStatus.NOT_FOUND,
                    assertThrows(ResponseStatusException.class, () -> media.read(request))
                            .getStatusCode());
            assertEquals(
                    HttpStatus.NOT_FOUND,
                    assertThrows(
                                    ResponseStatusException.class,
                                    () -> media.getById(PROJECT, first.getId()))
                            .getStatusCode());
            assertFalse(second.getIsDeleted());

            var deleted = media.deleteProject(PROJECT);
            assertEquals(1, deleted.getQueued());
            assertEquals(second.getId(), deleted.getItems().getFirst().getId());
            assertTrue(second.getIsDeleted());
            assertTrue(Files.isRegularFile(root.resolve(second.getFileKey())));
            assertEquals(0, media.deleteProject(PROJECT).getQueued());
        } finally {
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(
                            action ->
                                    action.afterCompletion(
                                            TransactionSynchronization.STATUS_COMMITTED));
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private MediaServiceImpl service(StorageMode mode) {
        var config = new MediaProperties(PROJECT, null, mode, root, 10, 8, 1_000_000);
        var projects =
                repository(
                        ProjectKeyRepository.class,
                        (proxy, method, args) -> {
                            assertArrayEquals(new Object[] {PROJECT, "ACTIVE"}, args);
                            return switch (method.getName()) {
                                case "findByCodeAndIsDeletedFalseAndStatus" -> {
                                    projectChecks++;
                                    yield Optional.of(new ProjectKeyEntity());
                                }
                                case "existsByCodeAndIsDeletedFalseAndStatus" -> true;
                                default ->
                                        throw new AssertionError(
                                                "Unexpected project operation " + method.getName());
                            };
                        });
        var assets =
                repository(
                        MediaAssetRepository.class,
                        (proxy, method, args) -> {
                            return switch (method.getName()) {
                                case "save", "saveAndFlush" -> {
                                    var asset = (MediaAsset) args[0];
                                    saved.put(asset.getId(), asset);
                                    yield asset;
                                }
                                case "findByPathAndIsDeletedFalse" ->
                                        saved.values().stream()
                                                .filter(
                                                        asset ->
                                                                !asset.getIsDeleted()
                                                                        && asset.getPath()
                                                                                .equals(args[0]))
                                                .findFirst();
                                case "existsByPathAndProjectAndIsDeletedFalse" ->
                                        saved.values().stream()
                                                .anyMatch(
                                                        asset ->
                                                                !asset.getIsDeleted()
                                                                        && asset.getPath()
                                                                                .equals(args[0])
                                                                        && asset.getProject()
                                                                                .equals(args[1]));
                                case "findByIdAndProjectAndIsDeletedFalse" ->
                                        Optional.ofNullable(saved.get(args[0]))
                                                .filter(
                                                        asset ->
                                                                !asset.getIsDeleted()
                                                                        && asset.getProject()
                                                                                .equals(args[1]));
                                case "findAllByProjectAndIsDeletedFalseOrderByPath" ->
                                        saved.values().stream()
                                                .filter(
                                                        asset ->
                                                                !asset.getIsDeleted()
                                                                        && asset.getProject()
                                                                                .equals(args[0]))
                                                .toList();
                                default ->
                                        throw new AssertionError(
                                                "Unexpected asset operation " + method.getName());
                            };
                        });
        var data =
                repository(
                        MediaAssetDataRepository.class,
                        (proxy, method, args) -> {
                            return switch (method.getName()) {
                                case "save" -> {
                                    var payload = (MediaAssetData) args[0];
                                    assertTrue(saved.containsKey(payload.getId()));
                                    payloads.put(payload.getId(), payload);
                                    yield payload;
                                }
                                case "mainBytes" ->
                                        Optional.ofNullable(payloads.get(args[0]))
                                                .map(MediaAssetData::getBase64Data);
                                case "small" ->
                                        Optional.ofNullable(payloads.get(args[0]))
                                                .flatMap(
                                                        payload ->
                                                                variant(
                                                                        payload.getSmallFileKey(),
                                                                        payload
                                                                                .getSmallBase64Data(),
                                                                        "image/jpeg"));
                                case "original" ->
                                        Optional.ofNullable(payloads.get(args[0]))
                                                .flatMap(
                                                        payload ->
                                                                variant(
                                                                        payload
                                                                                .getOriginalFileKey(),
                                                                        payload
                                                                                .getOriginalBase64Data(),
                                                                        payload
                                                                                .getOriginalContentType()));
                                default ->
                                        throw new AssertionError(
                                                "Unexpected payload operation " + method.getName());
                            };
                        });
        return new MediaServiceImpl(
                new ProjectKeyGuard(projects, new ProjectKeyGenerator()),
                assets,
                data,
                config,
                new MediaFiles(config),
                new ImageProcessor(config),
                Mappers.getMapper(MediaMapper.class),
                new PaginationMapper());
    }

    private static Optional<MediaAssetDataRepository.VariantPayload> variant(
            String fileKey, String base64, String type) {
        if (fileKey == null && base64 == null) return Optional.empty();
        return Optional.of(
                new MediaAssetDataRepository.VariantPayload() {
                    public String getFileKey() {
                        return fileKey;
                    }

                    public String getBase64() {
                        return base64;
                    }

                    public String getContentType() {
                        return type;
                    }
                });
    }

    private static <T> T repository(Class<T> type, InvocationHandler handler) {
        return type.cast(
                Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    private static MockMultipartFile png() throws IOException {
        return png(640, 320);
    }

    private static MockMultipartFile png(int width, int height) throws IOException {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB), "png", output);
        return new MockMultipartFile("file", "poster.png", "image/png", output.toByteArray());
    }
}
