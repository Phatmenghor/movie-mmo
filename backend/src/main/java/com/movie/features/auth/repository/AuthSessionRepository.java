package com.movie.features.auth.repository;

import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AuthSessionRepository {
    public record SessionState(UUID id, Instant expiresAt, Instant revokedAt) {}

    private final JdbcTemplate jdbc;

    public AuthSessionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void create(UUID id, long userId, Instant expiresAt) {
        jdbc.update(
                "INSERT INTO auth_sessions (id, user_id, expires_at, revoked_at) VALUES (?, ?, ?,"
                    + " NULL)",
                id,
                userId,
                Timestamp.from(expiresAt));
    }

    public Optional<SessionState> lockSession(UUID id) {
        return DataAccessUtils.optionalResult(
                jdbc.query(
                        "SELECT id, expires_at, revoked_at FROM auth_sessions WHERE id = ? FOR"
                            + " UPDATE",
                        (rs, rowNum) -> {
                            var revokedAt = rs.getTimestamp("revoked_at");
                            return new SessionState(
                                    rs.getObject("id", UUID.class),
                                    rs.getTimestamp("expires_at").toInstant(),
                                    revokedAt == null ? null : revokedAt.toInstant());
                        },
                        id));
    }

    public Optional<String> activeRole(UUID session, long id) {
        return DataAccessUtils.optionalResult(
                jdbc.queryForList(
                        """
                        SELECT u.role FROM auth_sessions s JOIN users u ON u.id = s.user_id
                        WHERE s.id = ? AND u.id = ? AND u.enabled AND NOT u.is_deleted
                            AND s.revoked_at IS NULL AND s.expires_at > now()
                        """,
                        String.class,
                        session,
                        id));
    }

    @Transactional
    public void revokeOther(long userId, UUID keep) {
        jdbc.update(
                """
                UPDATE auth_sessions SET revoked_at = now()
                WHERE user_id = ? AND revoked_at IS NULL AND id IS DISTINCT FROM ?
                """,
                userId,
                keep);
    }

    @Transactional
    public void revoke(UUID id, Instant now) {
        jdbc.update(
                "UPDATE auth_sessions SET revoked_at = ? WHERE id = ? AND revoked_at IS NULL",
                Timestamp.from(now),
                id);
    }

    @Transactional
    public void revokeByToken(String hash) {
        jdbc.update(
                """
                UPDATE auth_sessions s SET revoked_at = now() FROM refresh_tokens t
                WHERE s.id = t.session_id AND t.token_hash = ? AND s.revoked_at IS NULL
                """,
                hash);
    }

    @Transactional
    public void prune(Instant now) {
        jdbc.update("DELETE FROM auth_sessions WHERE expires_at <= ?", Timestamp.from(now));
    }
}
