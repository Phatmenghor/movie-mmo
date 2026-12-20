package com.movie.features.auth.models;

import com.movie.shared.domain.StringTrimEntityListener;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "refresh_tokens")
@EntityListeners(StringTrimEntityListener.class)
@AllArgsConstructor
@NoArgsConstructor
public class RefreshToken {
    @Id private String tokenHash;
    private UUID sessionId;
    private Instant consumedAt;

    public void consume() {
        consumedAt = Instant.now();
    }
}
