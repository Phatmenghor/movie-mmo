package com.movie.features.auth.repository;

import com.movie.features.auth.models.User;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends Repository<User, UUID> {
    String SELECT =
            """
            SELECT u.id,u.public_id,u.email,u.password_hash,u.role,u.enabled,u.display_name,
            CAST(u.profile AS text) AS profile,u.last_login_at,u.created_at,u.updated_at,u.created_by,u.updated_by,
            r.name AS role_name FROM users u JOIN roles r ON r.code=u.role
            """;

    @Query(value = SELECT + " WHERE u.id=:id AND NOT u.is_deleted", nativeQuery = true)
    Map<String, Object> get(long id);



    @Query(
            value = "SELECT id FROM users WHERE public_id=:id AND NOT is_deleted",
            nativeQuery = true)
    Long legacyId(UUID id);

    @Query(value = SELECT + " WHERE u.public_id IN (:ids) AND NOT u.is_deleted", nativeQuery = true)
    List<Map<String, Object>> byPublicIds(List<UUID> ids);

    @Query(
            value = SELECT + " WHERE u.email=:email AND NOT u.is_deleted FOR UPDATE OF u",
            nativeQuery = true)
    Map<String, Object> lockByEmail(String email);

    @Query(
            value = "SELECT id FROM users WHERE id=:id AND NOT is_deleted FOR UPDATE",
            nativeQuery = true)
    Optional<Long> lockAccount(long id);

    @Query(
            value =
                    """
                    SELECT u.id FROM users u JOIN auth_sessions s ON s.user_id=u.id
                    JOIN refresh_tokens t ON t.session_id=s.id WHERE t.token_hash=:hash FOR UPDATE OF u
                    """,
            nativeQuery = true)
    Optional<Long> lockRefreshOwner(String hash);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO users(email,password_hash,role) SELECT :email,:password,'ADMIN'
                    WHERE NOT EXISTS (SELECT 1 FROM users WHERE role='ADMIN' AND enabled AND NOT is_deleted)
                    ON CONFLICT(email) WHERE NOT is_deleted DO NOTHING
                    """,
            nativeQuery = true)
    void seedAdmin(String email, String password);

    @Modifying
    @Query(value = "UPDATE users SET last_login_at=now() WHERE id=:id", nativeQuery = true)
    void recordLogin(long id);

    @Transactional
    @Query(
            value =
                    """
                    INSERT INTO users(email,display_name,password_hash,role,enabled,profile,created_by,updated_by)
                    VALUES (:email,:name,:password,:role,:enabled,CAST(:profile AS jsonb),:actor,:actor) RETURNING id
                    """,
            nativeQuery = true)
    long createAccount(
            String email,
            String name,
            String password,
            String role,
            boolean enabled,
            String profile,
            String actor);

    @Modifying
    @Query(
            value =
                    """
                    UPDATE users SET display_name=:name, role=:role, enabled=:enabled, profile=profile || CAST(:profile AS jsonb),
                    updated_at=now(), updated_by=:actor, version=version+1 WHERE id=:id
                    """,
            nativeQuery = true)
    void updateAccount(
            long id, String name, String role, boolean enabled, String profile, String actor);

    @Modifying
    @Query(
            value =
                    """
                    UPDATE users SET display_name=:name, profile=profile || CAST(:profile AS jsonb), updated_at=now(),
                    updated_by=:actor, version=version+1 WHERE id=:id
                    """,
            nativeQuery = true)
    void updateProfile(long id, String name, String profile, String actor);

    @Modifying
    @Query(
            value =
                    """
                    UPDATE users SET enabled=false, is_deleted=true, deleted_at=now(), deleted_by=:actor,
                    updated_by=:actor, updated_at=now(), version=version+1 WHERE id=:id
                    """,
            nativeQuery = true)
    void deleteAccount(long id, String actor);

    @Modifying
    @Query(
            value =
                    "UPDATE users SET password_hash=:password, updated_at=now(), updated_by=:actor,"
                            + " version=version+1 WHERE id=:id",
            nativeQuery = true)
    void changePassword(long id, String password, String actor);

    @Query(
            value = "SELECT count(*) FROM users WHERE role=:role AND NOT is_deleted",
            nativeQuery = true)
    long countByRole(String role);

    @Query(
            value = "SELECT count(*) FROM users WHERE role='ADMIN' AND enabled AND NOT is_deleted",
            nativeQuery = true)
    long countActiveAdmins();
}
