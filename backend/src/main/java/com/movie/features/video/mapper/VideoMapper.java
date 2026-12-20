package com.movie.features.video.mapper;

import com.movie.features.video.dto.response.Capabilities;
import com.movie.features.video.dto.response.PlaybackSource;
import com.movie.features.video.dto.response.ProviderHealthResponse;
import com.movie.features.video.dto.response.ProviderResponse;
import com.movie.features.video.dto.response.SourceResponse;
import com.movie.features.video.dto.response.SourceVerificationResponse;
import com.movie.features.video.dto.response.ValidationResponse;
import com.movie.global.mapper.SqlValueMapper;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.Map;

@Mapper(
        componentModel = "spring",
        uses = SqlValueMapper.class,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface VideoMapper {
    ProviderResponse provider(Map<String, Object> row);

    SourceResponse source(Map<String, Object> row);

    ProviderHealthResponse health(Map<String, Object> row);

    PlaybackSource playbackSource(Map<String, Object> row);

    ValidationResponse validation(Map<String, Object> attributes);

    SourceVerificationResponse verification(Map<String, Object> attributes);

    default Capabilities capabilities(Object value) {
        return (Capabilities) value;
    }

    default SourceResponse sourceResponse(Object value) {
        return (SourceResponse) value;
    }
}
