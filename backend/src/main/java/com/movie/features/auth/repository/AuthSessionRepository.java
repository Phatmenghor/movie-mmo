package com.movie.features.auth.repository;

import com.movie.features.auth.models.AuthSession;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AuthSession s where s.id = :id")
    Optional<AuthSession> lockSession(UUID id);

    @Query(
            value =
                    """
                    SELECT u.role FROM auth_sessions s JOIN users u ON u.id=s.user_id
                    WHERE s.id=:session AND u.id=:id AND u.enabled AND NOT u.is_deleted AND s.revoked_at IS NULL AND s.expires_at > now()
                    """,
            nativeQuery = true)
    Optional<String> activeRole(UUID session, long id);

    @Transactional
    @Modifying
    @Query(
            value =
                    "UPDATE auth_sessions SET revoked_at=now() WHERE user_id=:userId AND revoked_at"
                            + " IS NULL AND id IS DISTINCT FROM :keep",
            nativeQuery = true)
    void revokeOther(long userId, UUID keep);

    @Transactional
    @Modifying
    @Query("update AuthSession s set s.revokedAt = :now where s.id = :id and s.revokedAt is null")
    void revoke(UUID id, Instant now);

    @Transactional
    @Query(
            value =
                    """
                    UPDATE auth_sessions s SET revoked_at=now() FROM refresh_tokens t
                    WHERE s.id=t.session_id AND t.token_hash=:hash AND s.revoked_at IS NULL RETURNING s.user_id
                    """,
            nativeQuery = true)
    Optional<Long> revokeByToken(String hash);

    @Transactional
    @Modifying
    @Query("delete from AuthSession s where s.expiresAt <= :now")
    void prune(Instant now);
}
