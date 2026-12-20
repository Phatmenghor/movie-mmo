package com.movie.features.auth.service.impl;
import com.movie.Security;
import com.movie.features.auth.dto.AuthDtos.LoginResponse;
import com.movie.features.admin.service.AuditLogService;
import com.movie.features.auth.repository.AccountRepository;
import com.movie.features.auth.mapper.UserMapper;
import com.movie.features.auth.service.AuthService;

import com.movie.security.jwt.JWTGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {
    private final JdbcTemplate db;
    private final AccountRepository users;
    private final AuditLogService audit;
    private final UserMapper mapper;
    private final JWTGenerator jwt;
    private final BCryptPasswordEncoder password;
    private final long refreshTtlMillis;
    private final SecureRandom random = new SecureRandom();


    public AuthServiceImpl(JdbcTemplate db, AccountRepository users, AuditLogService audit, JWTGenerator jwt, UserMapper mapper,
                BCryptPasswordEncoder password, @Value("${jwt.refresh-token-expiration}") long refreshTtlMillis) {
        this.db = db;
        this.users = users;
        this.audit = audit;
        this.mapper = mapper;
        this.jwt = jwt;
        this.password = password;
        this.refreshTtlMillis = refreshTtlMillis;
        if (refreshTtlMillis < 1000 || jwt.getAccessTokenTtlSeconds() < 1) {
            throw new IllegalArgumentException("Token lifetimes must be at least one second");
        }
    }

    @Transactional
    public Session login(String email, String value, String previousRefresh) {
        if (!Security.validEmail(email) || !Security.validPassword(value)) {
            audit.record(null, "LOGIN_FAILED", "AUTH", null);
            return null;
        }
        var rows = db.queryForList(AccountRepository.SELECT + " WHERE u.email=? AND NOT u.is_deleted FOR UPDATE OF u", email.toLowerCase(Locale.ROOT));
        if (rows.isEmpty() || !password.matches(value, (String) rows.getFirst().get("password_hash"))
                || !Boolean.TRUE.equals(rows.getFirst().get("enabled"))) {
            audit.record(null, "LOGIN_FAILED", "AUTH", null);
            return null;
        }
        var user = rows.getFirst();
        long id = ((Number) user.get("id")).longValue();
        UUID sessionId = UUID.randomUUID();
        var expiry = Instant.now().plusMillis(refreshTtlMillis);
        revokeByToken(previousRefresh);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at) VALUES (?,?,?)", sessionId, id, Timestamp.from(expiry));
        db.update("UPDATE users SET last_login_at=now() WHERE id=?", id);
        audit.record(id, "LOGIN", "AUTH", null);
        return issue(users.get(id), sessionId, expiry);
    }

    @Transactional
    public Session refresh(String token) {
        if (!validToken(token)) return null;
        String hash = hash(token);
        // Lock in user -> session order, matching account changes and session creation.
        var account = db.queryForList("""
            SELECT u.id FROM users u JOIN auth_sessions s ON s.user_id=u.id
            JOIN refresh_tokens t ON t.session_id=s.id WHERE t.token_hash=? FOR UPDATE OF u
            """, Long.class, hash);
        if (account.isEmpty()) return null;
        var rows = db.queryForList("""
            SELECT s.id,s.expires_at,s.revoked_at,t.consumed_at FROM auth_sessions s
            JOIN refresh_tokens t ON t.session_id=s.id WHERE t.token_hash=? FOR UPDATE OF s
            """, hash);
        if (rows.isEmpty()) return null;
        var row = rows.getFirst();
        var id = (UUID) row.get("id");
        var expiry = ((Timestamp) row.get("expires_at")).toInstant();
        var user = users.get(account.getFirst());
        if (user == null || row.get("revoked_at") != null || !expiry.isAfter(Instant.now()) || !Boolean.TRUE.equals(user.get("enabled"))) return null;
        if (row.get("consumed_at") != null) {
            revoke(id);
            audit.record(account.getFirst(), "REFRESH_REUSE", "AUTH", null);
            return null;
        }
        db.update("UPDATE refresh_tokens SET consumed_at=now() WHERE token_hash=?", hash);
        return issue(user, id, expiry);
    }

    @Transactional
    public void logout(String token, Security.Principal actor) {
        Long owner = revokeByToken(token);
        if (actor != null) {
            revoke(actor.sessionId());
            owner = Long.valueOf(actor.getName());
        }
        if (owner != null) audit.record(owner, "LOGOUT", "AUTH", null);
    }

    public void revokeOther(long userId, UUID keep) {
        db.update("UPDATE auth_sessions SET revoked_at=now() WHERE user_id=? AND revoked_at IS NULL AND id IS DISTINCT FROM ?", userId, keep);
    }

    private Long revokeByToken(String token) {
        if (!validToken(token)) return null;
        var ids = db.queryForList("""
            UPDATE auth_sessions s SET revoked_at=now() FROM refresh_tokens t
            WHERE s.id=t.session_id AND t.token_hash=? AND s.revoked_at IS NULL RETURNING s.user_id
            """, Long.class, hash(token));
        return ids.isEmpty() ? null : ids.getFirst();
    }

    private void revoke(UUID id) {
        db.update("UPDATE auth_sessions SET revoked_at=now() WHERE id=? AND revoked_at IS NULL", id);
    }

    private Session issue(Map<String, Object> user, UUID session, Instant expiry) {
        String token = randomToken();
        db.update("INSERT INTO refresh_tokens(token_hash,session_id) VALUES (?,?)", hash(token), session);
        var access = jwt.generateAccessToken(user.get("id").toString(), (String) user.get("email"), (String) user.get("role"), session.toString());
        return new Session(new LoginResponse(access, "Bearer", jwt.getAccessTokenTtlSeconds(), mapper.toResponse(user)),
                token, Math.max(1L, java.time.Duration.between(Instant.now(), expiry).toSeconds()));
    }

    public String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean validToken(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
