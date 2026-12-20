package com.movie.features.catalog.repository;

import com.movie.features.catalog.models.Ad;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AdRepository extends JpaRepository<Ad, Long>, JpaSpecificationExecutor<Ad> {
    java.util.List<Ad> findByEnabledTrueOrderByIdAsc();

    @org.springframework.transaction.annotation.Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE ads SET clicks=clicks+1 WHERE id=:id AND enabled
                    AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true')
                    """,
            nativeQuery = true)
    int countClick(long id);

    @org.springframework.transaction.annotation.Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE ads SET impressions=impressions+1 WHERE id=:id AND enabled
                    AND EXISTS (SELECT 1 FROM settings WHERE key='ads.enabled' AND value='true')
                    """,
            nativeQuery = true)
    int countImpression(long id);
}
