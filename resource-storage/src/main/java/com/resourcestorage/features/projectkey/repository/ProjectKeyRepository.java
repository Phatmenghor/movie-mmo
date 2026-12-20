package com.resourcestorage.features.projectkey.repository;

import com.resourcestorage.features.projectkey.model.ProjectKeyEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ProjectKeyRepository
        extends JpaRepository<ProjectKeyEntity, UUID>, JpaSpecificationExecutor<ProjectKeyEntity> {
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO media_projects (code, name, project_key, status) VALUES (:code, :code, :projectKey, 'ACTIVE')
                    ON CONFLICT (code) DO UPDATE
                    SET project_key = excluded.project_key,
                        status = 'ACTIVE'
                    WHERE media_projects.is_deleted = false
                    AND (media_projects.project_key IS DISTINCT FROM excluded.project_key
                         OR media_projects.status IS DISTINCT FROM 'ACTIVE')
                    """,
            nativeQuery = true)
    void bootstrap(String code, String projectKey);

    @Query(
            "select p.code from ProjectKeyEntity p where p.projectKey = :projectKey"
                    + " and p.isDeleted = false and p.status = 'ACTIVE'")
    Optional<String> resolveActiveKey(String projectKey);

    boolean existsByCodeAndIsDeletedFalseAndStatus(String code, String status);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<ProjectKeyEntity> findByCodeAndIsDeletedFalseAndStatus(String code, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProjectKeyEntity p where p.id = :id")
    Optional<ProjectKeyEntity> findForUpdate(UUID id);
}
