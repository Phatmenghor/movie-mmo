package com.movie.features.auth.models;

import jakarta.persistence.*;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken {
    @Id private String tokenHash;
    private UUID sessionId;
    private Instant consumedAt;

    public void consume() {
        consumedAt = Instant.now();
    }
}
