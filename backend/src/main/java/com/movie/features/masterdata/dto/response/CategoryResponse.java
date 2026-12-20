package com.movie.features.masterdata.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record CategoryResponse(
        long id,
        UUID public_id,
        String name,
        String name_km,
        String description,
        String image_url,
        int sort_order,
        String status,
        LocalDateTime created_at,
        LocalDateTime updated_at) {}
