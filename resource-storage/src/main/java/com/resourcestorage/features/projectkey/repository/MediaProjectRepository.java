package com.resourcestorage.features.projectkey.repository;

import com.resourcestorage.features.projectkey.model.MediaProject;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MediaProjectRepository
        extends JpaRepository<MediaProject, UUID>, JpaSpecificationExecutor<MediaProject> {
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO media_projects(code,key_hash,key_id,key_changed_at) VALUES (:code,:hash,gen_random_uuid(),now())
                    ON CONFLICT (code) DO UPDATE SET key_hash=excluded.key_hash,key_id=excluded.key_id,key_changed_at=excluded.key_changed_at
                    WHERE media_projects.deletion_requested_at IS NULL
                    AND media_projects.key_hash IS DISTINCT FROM excluded.key_hash
                    """,
            nativeQuery = true)
    void bootstrap(String code, byte[] hash);

    @Query(
            "select p.code from MediaProject p where p.keyHash = :hash and p.deletionRequestedAt is"
                    + " null")
    Optional<String> resolveActiveKey(byte[] hash);

    boolean existsByCode(String code);

    boolean existsByCodeAndDeletionRequestedAtIsNull(String code);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<MediaProject> findByCodeAndDeletionRequestedAtIsNull(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from MediaProject p where p.code = :code")
    Optional<MediaProject> findForUpdate(String code);

    @Query(
            value =
                    """
                    SELECT p.* FROM media_projects p
                    WHERE p.deletion_requested_at IS NOT NULL
                    AND NOT EXISTS (SELECT 1 FROM media_assets a WHERE a.project=p.code)
                    AND NOT EXISTS (SELECT 1 FROM media_file_cleanup f WHERE starts_with(f.file_key,p.code || '/'))
                    ORDER BY p.deletion_requested_at LIMIT 10 FOR UPDATE
                    """,
            nativeQuery = true)
    List<MediaProject> findRetiredReadyForCleanup();
}
