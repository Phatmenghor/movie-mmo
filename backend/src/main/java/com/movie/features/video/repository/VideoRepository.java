package com.movie.features.video.repository;

import com.movie.features.catalog.repository.MovieRepository;
import com.movie.features.video.models.VideoProvider;
import com.movie.features.video.specification.VideoProviderSpecification;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class VideoRepository {
    private final VideoQueries queries;
    private final MovieRepository movies;

    public boolean uploadEnabled(String provider) {
        return queries.exists(
                VideoProviderSpecification.enabled()
                        .and(VideoProviderSpecification.byCode(provider)));
    }

    public List<VideoProvider> enabledProviders() {
        return queries.findAll(VideoProviderSpecification.enabled(), Sort.by("id"));
    }

    public boolean movieExists(long id) {
        return movies.existsById(id);
    }

    public boolean hasEnabledSources(long id) {
        return queries.hasEnabledSources(id);
    }

    public List<Map<String, Object>> providers() {
        return queries.providers();
    }

    public Map<String, Object> provider(long id) {
        return record(queries.provider(id));
    }

    public VideoProvider findProvider(String code) {
        return queries.findByProviderCode(code).orElseThrow(VideoRepository::missing);
    }

    public List<Map<String, Object>> movieSources(long id) {
        return queries.movieSources(id);
    }

    public Map<String, Object> source(long id) {
        return record(queries.source(id));
    }

    public Map<String, Object> source(long movie, long id) {
        return record(queries.movieSource(movie, id));
    }

    public List<Map<String, Object>> publishedSources(long id) {
        if (!queries.moviePublished(id)) throw missing();
        return queries.publishedSources(id);
    }

    private static Map<String, Object> record(Map<String, Object> value) {
        if (value == null) throw missing();
        return value;
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }
}
