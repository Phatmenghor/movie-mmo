package com.movie.features.auth.service.impl;
import com.movie.config.Security;
import com.movie.features.auth.dto.response.LoginResponse;
import com.movie.features.admin.service.AuditLogService;
import com.movie.features.auth.repository.AccountRepository;
import com.movie.features.auth.mapper.UserMapper;
import com.movie.features.auth.service.AuthService;

import com.movie.security.jwt.JWTGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import com.movie.features.auth.models.AuthSession;
import com.movie.features.auth.models.RefreshToken;
import com.movie.features.auth.repository.AuthSessionRepository;
import com.movie.features.auth.repository.RefreshTokenRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service

public class AuthServiceImpl implements AuthService {
    private final AuthSessionRepository sessions;
    private final RefreshTokenRepository tokens;
    private final AccountRepository users;
    private final AuditLogService audit;
    private final UserMapper mapper;
    private final JWTGenerator jwt;
    private final BCryptPasswordEncoder password;
    private final long refreshTtlMillis;
    private final SecureRandom random = new SecureRandom();


    public AuthServiceImpl(AuthSessionRepository sessions, RefreshTokenRepository tokens, AccountRepository users, AuditLogService audit, JWTGenerator jwt, UserMapper mapper,
                BCryptPasswordEncoder password, @Value("${jwt.refresh-token-expiration}") long refreshTtlMillis) {
        this.sessions = sessions;
        this.tokens = tokens;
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
        var user = users.lockByEmail(email.toLowerCase(Locale.ROOT));
        if (user == null || !password.matches(value, (String) user.get("password_hash"))
                || !Boolean.TRUE.equals(user.get("enabled"))) {
            audit.record(null, "LOGIN_FAILED", "AUTH", null);
            return null;
        }
        long id = ((Number) user.get("id")).longValue();
        UUID sessionId = UUID.randomUUID();
        var expiry = Instant.now().plusMillis(refreshTtlMillis);
        revokeByToken(previousRefresh);
        sessions.saveAndFlush(new AuthSession(sessionId, id, expiry, null));
        users.recordLogin(id);
        audit.record(id, "LOGIN", "AUTH", null);
        return issue(users.get(id), sessionId, expiry);
    }

    @Transactional
    public Session refresh(String token) {
        if (!validToken(token)) return null;
        String hash = hash(token);
        // Lock in user -> session order, matching account changes and session creation.
        var account = users.lockRefreshOwner(hash);
        if (account.isEmpty()) return null;
        var credential = tokens.findById(hash).orElse(null);
        if (credential == null) return null;
        var session = sessions.lockSession(credential.getSessionId()).orElse(null);
        if (session == null) return null;
        var id = session.getId();
        var expiry = session.getExpiresAt();
        var user = users.get(account.get());
        if (user == null || session.getRevokedAt() != null || !expiry.isAfter(Instant.now()) || !Boolean.TRUE.equals(user.get("enabled"))) return null;
        if (credential.getConsumedAt() != null) {
            revoke(id);
            audit.record(account.get(), "REFRESH_REUSE", "AUTH", null);
            return null;
        }
        credential.consume();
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
        sessions.revokeOther(userId, keep);
    }

    private Long revokeByToken(String token) {
        return validToken(token) ? sessions.revokeByToken(hash(token)).orElse(null) : null;
    }

    private void revoke(UUID id) { sessions.revoke(id, Instant.now()); }

    private Session issue(Map<String, Object> user, UUID session, Instant expiry) {
        String token = randomToken();
        tokens.save(new RefreshToken(hash(token), session, null));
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
