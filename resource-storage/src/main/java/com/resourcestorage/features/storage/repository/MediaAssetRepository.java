package com.resourcestorage.features.storage.repository;

import com.resourcestorage.features.storage.model.MediaAsset;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MediaAssetRepository
        extends JpaRepository<MediaAsset, UUID>, JpaSpecificationExecutor<MediaAsset> {

    Optional<MediaAsset> findByPathAndIsDeletedFalse(String path);

    Optional<MediaAsset> findByIdAndProjectAndIsDeletedFalse(UUID id, String project);

    List<MediaAsset> findAllByProjectAndIsDeletedFalseOrderByPath(String project);

    @Query("""
            select a.category as category, count(a) as count, sum(a.decodedBytes) as bytes
            from MediaAsset a
            where a.project = :project and a.isDeleted = false
            group by a.category
            """)
    List<CategoryTotals> measure(String project);

    interface CategoryTotals {
        String getCategory();

        long getCount();

        long getBytes();
    }
}
