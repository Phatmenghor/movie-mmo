package com.movie.features.auth.models;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(name = "auth_sessions")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthSession {
    @Id
    private UUID id;
    private long userId;
    private Instant expiresAt;
    private Instant revokedAt;
}
