package com.movie.features.video.models;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "video_providers")
@Getter
public class VideoProvider {
    @Id
    private Long id;
    private String providerCode;
    private String displayName;
    private int priority;
    private boolean enabled;
}
