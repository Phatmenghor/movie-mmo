package com.movie.features.video.models;

import com.movie.shared.domain.StringTrimEntityListener;

import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "video_providers")
@EntityListeners(StringTrimEntityListener.class)
public class VideoProvider {
    @Id private Long id;
    private String providerCode;
    private String displayName;
    private int priority;
    private boolean enabled;
}
