package com.resourcestorage.features.storage.service.impl;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.exception.ApiException;
import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.DeletedAssets;
import com.resourcestorage.features.storage.dto.response.EncodedImage;
import com.resourcestorage.features.storage.dto.response.EncodedImageVariants;
import com.resourcestorage.features.storage.dto.response.StoredImageResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.mapper.MediaMapper;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.features.storage.model.MediaAssetData;
import com.resourcestorage.features.storage.repository.MediaAssetDataRepository;
import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.features.storage.specification.MediaAssetSpecification;
import com.resourcestorage.shared.component.ProjectKeyGuard;
import com.resourcestorage.shared.constant.HttpErrorCode;
import com.resourcestorage.shared.dto.PaginationResponse;
import com.resourcestorage.shared.enums.ImageSize;
import com.resourcestorage.shared.enums.StorageMode;
import com.resourcestorage.shared.enums.VariantMode;
import com.resourcestorage.shared.mapper.PaginationMapper;
import com.resourcestorage.shared.pagination.PaginationUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MediaServiceImpl implements MediaService {

    private static final Map<String, String> SORT =
            Map.of("path", "path", "size", "bytes", "bytes", "bytes", "modified", "createdAt");

    private final ProjectKeyGuard projectKeys;
    private final MediaAssetRepository assets;
    private final MediaAssetDataRepository assetData;
    private final MediaProperties config;
    private final MediaFiles files;
    private final ImageProcessor processor;
    private final MediaMapper mapper;
    private final PaginationMapper pagination;

    @Override
    @Transactional
    public UploadResponse upload(String project, UploadImage request) {
        projectKeys.lockActive(project);

        var compressed = processor.encode(request.getFile(), request.getVariants());
        return store(
                project,
                request.getFile(),
                new EncodedImageVariants(compressed, null, null),
                false,
                request.getVariants() == VariantMode.SMALL);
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

        projectKeys.lockActive(project);

        return incoming.stream()
                .map(file -> store(project, file, processor.encodeBatch(file), true, false))
                .toList();
    }

    private UploadResponse store(
            String project,
            MultipartFile file,
            EncodedImageVariants images,
            boolean batch,
            boolean smallOnly) {
        var primary = images.getPrimary();
        byte[] bytes = primary.getBytes();
        UUID id = UUID.randomUUID();
        Instant created = Instant.now();
        String month = YearMonth.from(created.atZone(ZoneOffset.UTC)).toString();
        String prefix = project + "/" + month + "/" + id;

        String filename =
                Objects.toString(file.getOriginalFilename(), "image")
                        .replaceAll("[^\\p{L}\\p{N}. _-]", "_");
        if (filename.length() > 200) {
            filename = filename.substring(0, 200);
        }

        var asset = new MediaAsset();
        asset.setId(id);
        asset.setCreatedAt(created);
        asset.setProject(project);
        asset.setFilename(filename);
        asset.setPath("/media/" + prefix);
        asset.setContentType(primary.getContentType());
        asset.setBytes(bytes.length);
        storeDimensions(asset, smallOnly ? ImageSize.SMALL : ImageSize.MEDIUM, primary);
        if (batch) {
            storeDimensions(asset, ImageSize.SMALL, images.getSmall());
            storeDimensions(asset, ImageSize.ORIGINAL, images.getOriginal());
        }

        boolean database = config.getStorageMode() == StorageMode.DATABASE;
        if (!database) asset.setFileKey(writeFile(prefix + ".jpg", bytes));

        var saved = database || batch ? assets.saveAndFlush(asset) : assets.save(asset);
        if (database || batch) {
            var data = new MediaAssetData();
            data.setId(saved.getId());
            data.setCreatedAt(created);
            if (database) data.setBase64Data(base64(bytes));
            if (batch) {
                data.setOriginalContentType(images.getOriginal().getContentType());
                if (database) {
                    data.setSmallBase64Data(base64(images.getSmall().getBytes()));
                    data.setOriginalBase64Data(base64(images.getOriginal().getBytes()));
                } else {
                    data.setSmallFileKey(writeFile(prefix + "-small.jpg", images.getSmall().getBytes()));
                    data.setOriginalFileKey(writeFile(prefix + "-original", images.getOriginal().getBytes()));
                }
            }
            assetData.save(data);
        }
        return mapper.toUpload(saved, batch);
    }

    private static void storeDimensions(MediaAsset asset, ImageSize size, EncodedImage image) {
        long bytes = image.getBytes().length;
        switch (size) {
            case SMALL -> {
                asset.setSmallBytes(bytes);
                asset.setSmallWidth(image.getWidth());
                asset.setSmallHeight(image.getHeight());
            }
            case MEDIUM -> {
                asset.setMediumBytes(bytes);
                asset.setMediumWidth(image.getWidth());
                asset.setMediumHeight(image.getHeight());
            }
            case ORIGINAL -> {
                asset.setOriginalBytes(bytes);
                asset.setOriginalWidth(image.getWidth());
                asset.setOriginalHeight(image.getHeight());
            }
        }
    }

    private String writeFile(String fileKey, byte[] bytes) {
        try {
            files.write(fileKey, bytes);
            removeOnRollback(fileKey);
            return fileKey;
        } catch (IOException error) {
            throw storageError(error);
        }
    }

    private static String base64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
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
        var asset =
                assets.findByPathAndIsDeletedFalse(request.getPath())
                        .orElseThrow(() -> ApiException.notFound("Image not found"));

        try {
            var payload =
                    switch (request.getSize()) {
                        case SMALL -> assetData.small(asset.getId());
                        case ORIGINAL -> assetData.original(asset.getId());
                        case MEDIUM ->
                                java.util.Optional.<MediaAssetDataRepository.VariantPayload>empty();
                    };
            if (payload.isPresent()) {
                var variant = payload.get();
                return image(
                        asset.getId(),
                        variant.getContentType(),
                        readBytes(variant.getFileKey(), variant.getBase64()));
            }
            if (request.getSize() == ImageSize.ORIGINAL)
                throw ApiException.notFound("Original image not found");
            byte[] bytes =
                    asset.getFileKey() != null
                            ? files.read(asset.getFileKey())
                            : readBytes(
                                    null,
                                    assetData
                                            .mainBytes(asset.getId())
                                            .orElseThrow(
                                                    () ->
                                                            ApiException.notFound(
                                                                    "Image not found")));
            return image(asset.getId(), asset.getContentType(), bytes);
        } catch (NoSuchFileException error) {
            throw ApiException.notFound("Image not found");
        } catch (IOException error) {
            throw storageError(error);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<AssetResponse> mediaAssets(String project, AssetFilter filter) {
        var page =
                assets.findAll(
                        MediaAssetSpecification.filter(project, filter),
                        PaginationUtils.createPageable(
                                filter.getPageNo(),
                                filter.getPageSize(),
                                filter.getSortBy(),
                                filter.getSortDirection(),
                                SORT,
                                "createdAt",
                                "id"));

        return pagination.toPaginationResponse(page.map(mapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public AssetResponse getById(String project, UUID id) {
        return assets.findByIdAndProjectAndIsDeletedFalse(id, project)
                .map(mapper::toResponse)
                .orElseThrow(() -> ApiException.notFound("Image not found"));
    }

    @Override
    @Transactional
    public AssetResponse delete(String project, UUID id) {
        var asset =
                assets.findByIdAndProjectAndIsDeletedFalse(id, project)
                        .orElseThrow(() -> ApiException.notFound("Image not found"));

        asset.setIsDeleted(true);

        return mapper.toResponse(asset);
    }

    @Override
    @Transactional
    public DeletedAssets deleteProject(String project) {
        var activeAssets = assets.findAllByProjectAndIsDeletedFalseOrderByPath(project);
        activeAssets.forEach(asset -> asset.setIsDeleted(true));

        return new DeletedAssets(
                activeAssets.size(), activeAssets.stream().map(mapper::toResponse).toList());
    }

    private StoredImageResponse image(UUID id, String type, byte[] bytes) {
        return new StoredImageResponse(type, bytes.length, id, new ByteArrayResource(bytes));
    }

    private byte[] readBytes(String key, String encoded) throws IOException {
        return key != null ? files.read(key) : Base64.getDecoder().decode(encoded);
    }

    private static ResponseStatusException storageError(IOException error) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Image storage unavailable", error);
    }
}
