package com.movie.shared.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

@Component
public class JWTGenerator {

    public static final String TYPE_ACCESS = "access";

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        if (jwtSecret == null
                || jwtSecret.startsWith("${")
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET is not configured or is too short (minimum 32 bytes). "
                            + "Set the JWT_SECRET environment variable before starting.");
        }
        this.signingKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public long getAccessTokenTtlSeconds() {
        return jwtExpiration / 1000;
    }

    public String generateAccessToken(String userId, String email, String role, String sessionId) {
        Date now = new Date();
        return Jwts.builder()
                .issuer("shadowmovies")
                .subject(email)
                .claim("sid", sessionId)
                .claim("userId", userId)
                .claim("role", role)
                .claim("type", TYPE_ACCESS)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + jwtExpiration))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<Claims> parseClaimsQuietly(String token) {
        try {
            return Optional.of(
                    Jwts.parser()
                            .verifyWith(signingKey)
                            .requireIssuer("shadowmovies")
                            .build()
                            .parseSignedClaims(token)
                            .getPayload());
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
