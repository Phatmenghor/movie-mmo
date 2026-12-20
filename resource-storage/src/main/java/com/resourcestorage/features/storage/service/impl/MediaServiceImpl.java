package com.resourcestorage.features.storage.service.impl;

import com.resourcestorage.config.MediaProperties;
import com.resourcestorage.exception.ApiException;
import com.resourcestorage.features.storage.dto.filter.AssetFilter;
import com.resourcestorage.features.storage.dto.request.ImageReadRequest;
import com.resourcestorage.features.storage.dto.request.UploadImage;
import com.resourcestorage.features.storage.dto.request.UploadImages;
import com.resourcestorage.features.storage.dto.response.AssetResponse;
import com.resourcestorage.features.storage.dto.response.CategoryMetrics;
import com.resourcestorage.features.storage.dto.response.DeletedAssets;
import com.resourcestorage.features.storage.dto.response.StorageMetrics;
import com.resourcestorage.features.storage.dto.response.StorageResponse;
import com.resourcestorage.features.storage.dto.response.StoredImageResponse;
import com.resourcestorage.features.storage.dto.response.UploadResponse;
import com.resourcestorage.features.storage.mapper.MediaMapper;
import com.resourcestorage.features.storage.model.MediaAsset;
import com.resourcestorage.features.storage.repository.MediaAssetRepository;
import com.resourcestorage.features.storage.service.MediaService;
import com.resourcestorage.features.storage.specification.MediaAssetSpecification;
import com.resourcestorage.shared.component.ProjectKeyGuard;
import com.resourcestorage.shared.constant.HttpErrorCode;
import com.resourcestorage.shared.dto.PaginationResponse;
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
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MediaServiceImpl implements MediaService {

    private static final Map<String, String> SORT =
            Map.of("path", "path", "size", "decodedBytes", "modified", "createdAt");

    private final ProjectKeyGuard projectKeys;
    private final MediaAssetRepository assets;
    private final MediaProperties config;
    private final MediaFiles files;
    private final ImageProcessor processor;
    private final MediaMapper mapper;
    private final PaginationMapper pagination;

    @Override
    @Transactional
    public UploadResponse upload(String project, UploadImage request) {
        projectKeys.lockActive(project);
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
        projectKeys.lockActive(project);
        return incoming.stream()
                .map(file -> store(project, file, request.getCategory(), request.getVariants()))
                .toList();
    }

    private UploadResponse store(
            String project, MultipartFile file, String category, VariantMode mode) {
        var image = processor.encode(file, mode);
        byte[] bytes = image.getData();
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
                        image.getWidth(),
                        image.getHeight(),
                        bytes.length,
                        image.getEtag(),
                        created);

        if (config.getStorageMode() == StorageMode.DATABASE) {
            asset.setBase64Data(Base64.getEncoder().encodeToString(bytes));
        } else {
            String fileKey = prefix + ".jpg";
            try {
                files.write(fileKey, bytes);
                removeOnRollback(fileKey);
            } catch (IOException error) {
                throw storageError(error);
            }
            asset.setFileKey(fileKey);
        }

        return mapper.toUpload(assets.save(asset));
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
        var asset = assets.findByPathAndIsDeletedFalse(request.getPath())
                .orElseThrow(MediaServiceImpl::missing);
        try {
            byte[] bytes;
            if (asset.getBase64Data() != null) {
                bytes = Base64.getDecoder().decode(asset.getBase64Data());
            } else if (asset.getFileKey() != null) {
                bytes = files.read(asset.getFileKey());
            } else {
                throw missing();
            }
            return new StoredImageResponse(
                    asset.getContentType(), bytes.length, asset.getEtag(), new ByteArrayResource(bytes));
        } catch (NoSuchFileException error) {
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
                .orElseThrow(MediaServiceImpl::missing);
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
                        config.getStorageMode() == StorageMode.DATABASE ? "database" : "file",
                        free,
                        total),
                0);
    }

    @Override
    @Transactional
    public AssetResponse delete(String project, UUID id) {
        var asset = assets.findByIdAndProjectAndIsDeletedFalse(id, project)
                .orElseThrow(MediaServiceImpl::missing);
        asset.setIsDeleted(true);
        return mapper.toResponse(asset);
    }

    @Override
    @Transactional
    public DeletedAssets deleteProject(String project) {
        var activeAssets = assets.findAllByProjectAndIsDeletedFalseOrderByPath(project);
        activeAssets.forEach(asset -> asset.setIsDeleted(true));
        return new DeletedAssets(activeAssets.size(), activeAssets.stream().map(mapper::toResponse).toList());
    }

    @Override
    public String asset(String project, String value, String category) {
        if (value == null || value.isBlank()) return null;
        if (!projectKeys.isActive(project)) throw missing();
        final String path;
        try {
            path = URI.create(value.strip()).getPath();
        } catch (IllegalArgumentException error) {
            throw badPath();
        }
        if (path == null || !path.startsWith("/media/")) throw badPath();
        return assets.findByPathAndIsDeletedFalse(path)
                .filter(row -> project.equals(row.getProject()))
                .filter(row -> category.equals(row.getCategory()) || "general".equals(row.getCategory()))
                .map(MediaAsset::getPath)
                .orElseThrow(MediaServiceImpl::badPath);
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
