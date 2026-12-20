package com.movie.features.video.repository;

import com.movie.features.video.models.VideoProvider;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

public interface VideoQueries
        extends Repository<VideoProvider, Long>, JpaSpecificationExecutor<VideoProvider> {
    String PROVIDERS =
            """
            SELECT p.id, p.provider_code, p.display_name, p.enabled, p.priority, CAST(p.configuration AS text) AS configuration,
            p.manual_upload_enabled, p.auto_upload_available, p.connection_status, p.last_verified_at,
            COALESCE(h.health_status,'UNKNOWN') AS health_status, COALESCE(h.failure_count,0) AS failure_count,
            h.last_error_code, h.last_checked_at
            FROM video_providers p LEFT JOIN video_provider_health h ON h.provider_id=p.id\
            """;
    String SOURCE_COLUMNS =
            """
            SELECT s.id, s.movie_id, p.provider_code AS provider, s.provider_id, s.external_video_id, s.source_url, s.embed_url,
            s.display_name, s.priority, s.enabled, s.status, s.duration_seconds, s.last_checked_at, s.last_success_at
            """;
    String SOURCES =
            SOURCE_COLUMNS
                    + "FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id";

    java.util.Optional<VideoProvider> findByProviderCode(String code);

    @Query(
            value =
                    "SELECT EXISTS(SELECT 1 FROM movie_video_sources WHERE movie_id=:id AND"
                            + " enabled)",
            nativeQuery = true)
    boolean hasEnabledSources(long id);

    @Query(
            value = "SELECT EXISTS(SELECT 1 FROM movies WHERE id=:id AND published)",
            nativeQuery = true)
    boolean moviePublished(long id);

    @Query(value = PROVIDERS + " ORDER BY p.priority, p.id", nativeQuery = true)
    List<Map<String, Object>> providers();

    @Query(value = PROVIDERS + " WHERE p.id=:id", nativeQuery = true)
    Map<String, Object> provider(long id);

    @Query(value = SOURCES + " WHERE s.movie_id=:id ORDER BY s.priority,s.id", nativeQuery = true)
    List<Map<String, Object>> movieSources(long id);

    @Query(value = SOURCES + " WHERE s.id=:id", nativeQuery = true)
    Map<String, Object> source(long id);

    @Query(value = SOURCES + " WHERE s.id=:id AND s.movie_id=:movieId", nativeQuery = true)
    Map<String, Object> movieSource(long movieId, long id);

    @Query(
            value =
                    """
                    SELECT s.id, p.provider_code AS provider, s.display_name, s.embed_url, s.external_video_id, s.priority, s.duration_seconds,
                    COALESCE(h.health_status,'UNKNOWN') AS health
                    FROM movie_video_sources s JOIN video_providers p ON p.id=s.provider_id
                    LEFT JOIN video_provider_health h ON h.provider_id=p.id
                    WHERE s.movie_id=:id AND s.enabled AND p.enabled AND s.status<>'BROKEN'
                    ORDER BY (COALESCE(h.health_status,'UNKNOWN')='DOWN'), s.priority, p.priority, s.id
                    """,
            nativeQuery = true)
    List<Map<String, Object>> publishedSources(long id);

    @Query(
            value =
                    """
                    SELECT COALESCE((SELECT string_agg(o, ',') FROM video_providers p,
                    jsonb_array_elements_text(p.configuration->'allowed_origins') o WHERE p.provider_code='PEERTUBE'),'')
                    """,
            nativeQuery = true)
    String approvedOrigins();

    @Query(
            value =
                    """
                    SELECT p.id AS provider_id, p.provider_code, p.enabled, COALESCE(h.health_status,'UNKNOWN') AS health_status,
                    COALESCE(h.failure_count,0) AS failure_count, h.last_error_code, h.last_checked_at,
                    (SELECT count(*) FROM movie_video_sources s WHERE s.provider_id=p.id) AS sources,
                    (SELECT count(*) FROM movie_video_sources s WHERE s.provider_id=p.id AND s.status='BROKEN') AS broken_sources
                    FROM video_providers p LEFT JOIN video_provider_health h ON h.provider_id=p.id ORDER BY p.priority, p.id
                    """,
            nativeQuery = true)
    List<Map<String, Object>> health();

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE video_providers SET enabled=COALESCE(:enabled,enabled), priority=COALESCE(:priority,priority),
                    display_name=COALESCE(:name,display_name), manual_upload_enabled=COALESCE(:manual,manual_upload_enabled),
                    configuration=COALESCE(CAST(:configuration AS jsonb),configuration), updated_at=now() WHERE id=:id
                    """,
            nativeQuery = true)
    void updateProvider(
            long id,
            Boolean enabled,
            Integer priority,
            String name,
            Boolean manual,
            String configuration);

    @Transactional
    @Modifying
    @Query(
            value =
                    "UPDATE video_providers SET connection_status=:status, last_verified_at=now()"
                            + " WHERE id=:id",
            nativeQuery = true)
    void updateConnection(long id, String status);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO video_provider_health(provider_id,health_status,failure_count,last_error_code,last_checked_at,updated_at)
                    VALUES (:id,:status,:failures,:reason,now(),now()) ON CONFLICT(provider_id)
                    DO UPDATE SET health_status=EXCLUDED.health_status, failure_count=EXCLUDED.failure_count,
                    last_error_code=EXCLUDED.last_error_code, last_checked_at=now(), updated_at=now()
                    """,
            nativeQuery = true)
    void saveHealth(long id, String status, int failures, String reason);

    @Query(
            value =
                    "SELECT COALESCE((SELECT failure_count FROM video_provider_health WHERE"
                            + " provider_id=:id),0)",
            nativeQuery = true)
    int failureCount(long id);

    @Query(
            value =
                    "SELECT EXISTS(SELECT 1 FROM movie_video_sources WHERE movie_id=:id AND"
                            + " embed_url=:url)",
            nativeQuery = true)
    boolean sourceExists(long id, String url);

    @Transactional
    @Query(
            value =
                    """
                    INSERT INTO movie_video_sources(movie_id,provider_id,external_video_id,source_url,embed_url,display_name,priority,enabled)
                    VALUES (:movie,:provider,:external,:source,:embed,:name,:priority,:enabled) RETURNING id
                    """,
            nativeQuery = true)
    long createSource(
            long movie,
            long provider,
            String external,
            String source,
            String embed,
            String name,
            int priority,
            boolean enabled);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE movie_video_sources SET display_name=COALESCE(:name,display_name), priority=COALESCE(:priority,priority),
                    enabled=COALESCE(:enabled,enabled), updated_at=now() WHERE id=:id
                    """,
            nativeQuery = true)
    void updateSource(long id, String name, Integer priority, Boolean enabled);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE movie_video_sources SET last_checked_at=now(),
                    status=CASE WHEN :verified='true' THEN 'ACTIVE' WHEN :verified='false' THEN 'BROKEN' ELSE status END,
                    duration_seconds=COALESCE(:duration,duration_seconds) WHERE id=:id
                    """,
            nativeQuery = true)
    void verifySource(long id, String verified, Integer duration);

    @Transactional
    @Query(
            value =
                    "WITH deleted AS (DELETE FROM movie_video_sources WHERE id=:id AND"
                            + " movie_id=:movie RETURNING *) "
                            + SOURCE_COLUMNS
                            + "FROM deleted s JOIN video_providers p ON p.id=s.provider_id",
            nativeQuery = true)
    Map<String, Object> deleteSource(long id, long movie);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    INSERT INTO video_playback_events(movie_id,source_id,event_type,error_code)
                    SELECT m.id, s.id, :event, :error FROM movies m LEFT JOIN movie_video_sources s
                    ON s.id=:source AND s.movie_id=m.id WHERE m.id=:movie AND m.published
                    """,
            nativeQuery = true)
    int storePlayback(long movie, Long source, String event, String error);

    @Transactional
    @Modifying
    @Query(
            value =
                    """
                    UPDATE movie_video_sources SET last_success_at=now(), status=CASE WHEN status='BROKEN' THEN 'UNVERIFIED' ELSE status END
                    WHERE id=:id AND movie_id=:movie
                    """,
            nativeQuery = true)
    void markPlayed(long id, long movie);

    @Transactional
    @Modifying
    @Query(
            value =
                    "DELETE FROM video_playback_events WHERE created_at < now() - interval '30"
                            + " days'",
            nativeQuery = true)
    void prunePlaybackEvents();
}
