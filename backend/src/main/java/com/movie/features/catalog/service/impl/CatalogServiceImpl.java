package com.movie.features.catalog.service.impl;

import lombok.RequiredArgsConstructor;
import com.movie.features.catalog.dto.request.Genre;
import com.movie.features.catalog.dto.request.Movie;
import com.movie.features.catalog.dto.request.Ad;
import com.movie.features.catalog.dto.request.AdsSettingsRequest;
import com.movie.features.catalog.dto.response.AdsSettingsResponse;
import com.movie.features.catalog.dto.request.CatalogFilter;
import com.movie.features.catalog.dto.request.MovieFilter;
import com.movie.features.catalog.dto.request.AdFilter;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.service.CatalogService;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import com.movie.features.media.service.MediaReferences;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import com.movie.features.catalog.repository.MovieRepository;
import com.movie.features.catalog.repository.GenreRepository;
import com.movie.features.catalog.repository.AdRepository;
import com.movie.features.catalog.repository.CatalogSettingRepository;
import com.movie.features.video.repository.VideoRepository;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {
    private final MovieRepository movies;
    private final GenreRepository genres;
    private final AdRepository ads;
    private final CatalogSettingRepository settings;
    private final VideoRepository videos;
    private final MediaReferences media;
    private final CatalogRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;

    @Override
    public void event(long id, String event) {
        changed(event.equals("click") ? ads.countClick(id) : ads.countImpression(id));
    }

    @Override
    public PaginationResponse<MovieResponse> searchMovies(MovieFilter filter) {
        return pagination.toPaginationResponse(repository.searchMovies(filter));
    }

    @Transactional
    @Override
    public MovieResponse createMovie(Movie movie) {
        return mapper.movie(saveMovie(null, movie));
    }

    @Transactional
    @Override
    public MovieResponse updateMovie(long id, Movie movie) {
        return mapper.movie(saveMovie(id, movie));
    }

    private com.movie.features.catalog.models.Movie saveMovie(Long id, Movie request) {
        media.lock();
        var record = id == null ? new com.movie.features.catalog.models.Movie() : movies.findById(id).orElseThrow(CatalogServiceImpl::missing);
        String poster = media.asset(request.poster(), "posters");
        String backdrop = media.asset(request.backdrop(), "banners");
        String thumbnail = media.asset(request.thumbnail(), "thumbnails");
        if (request.release_year() == null || request.release_year() < 1888 || request.release_year() > 2200
                || request.rating() == null || request.rating().compareTo(BigDecimal.ZERO) < 0
                || request.rating().compareTo(BigDecimal.TEN) > 0) throw bad("Check release year and rating");
        if (request.published() && id == null) throw bad("Save the movie as a draft, add a video source, then publish it");
        if (request.published() && !record.isPublished() && !videos.hasEnabledSources(id))
            throw bad("Add at least one video source before publishing");
        media.queuePath(record.getPoster(), poster);
        media.queuePath(record.getBackdrop(), backdrop);
        media.queuePath(record.getThumbnail(), thumbnail);
        record.setTitle(required(request.title(), 200));
        record.setSynopsis(required(request.synopsis(), 12000));
        record.setReleaseYear(request.release_year());
        record.setRating(request.rating());
        record.setGenre(request.genre_id() == null ? null : genres.getReferenceById(request.genre_id()));
        record.setFeatured(request.featured());
        record.setTrending(request.trending());
        record.setPublished(request.published());
        record.setPoster(poster);
        record.setBackdrop(backdrop);
        record.setThumbnail(thumbnail);
        record.setTitleKm(translated(request.title_km(), 200, record.getTitleKm()));
        record.setSynopsisKm(translated(request.synopsis_km(), 12000, record.getSynopsisKm()));
        record.setSummaryEn(translated(request.summary_en(), 1000, record.getSummaryEn()));
        record.setSummaryKm(translated(request.summary_km(), 1000, record.getSummaryKm()));
        return movies.saveAndFlush(record);
    }

    @Transactional
    @Override
    public MovieResponse deleteMovie(long id) {
        media.lock();
        var movie = movies.findById(id).orElseThrow(CatalogServiceImpl::missing);
        media.queuePath(movie.getPoster(), null);
        media.queuePath(movie.getBackdrop(), null);
        media.queuePath(movie.getThumbnail(), null);
        var deleted = mapper.movie(movie);
        movies.delete(movie);
        return deleted;
    }

    @Override
    public PaginationResponse<GenreResponse> searchGenres(CatalogFilter filter) {
        return pagination.toPaginationResponse(repository.searchGenres(filter));
    }

    private static String translated(String value, int max) {
        return value == null || value.isBlank() ? null : required(value, max);
    }

    private static String translated(String value, int max, Object previous) {
        return value == null ? (String) previous : translated(value, max);
    }

    @Transactional
    @Override
    public GenreResponse createGenre(Genre genre) {
        media.lock();
        return saveGenre(new com.movie.features.catalog.models.Genre(), genre);
    }

    @Transactional
    @Override
    public GenreResponse updateGenre(long id, Genre genre) {
        media.lock();
        return saveGenre(genres.findById(id).orElseThrow(CatalogServiceImpl::missing), genre);
    }

    private GenreResponse saveGenre(com.movie.features.catalog.models.Genre record, Genre request) {
        if (request.image() != null) {
            String image = media.asset(request.image(), "genres");
            media.queuePath(record.getImage(), image);
            record.setImage(image);
        }
        record.setName(required(request.name(), 80));
        record.setNameKm(translated(request.name_km(), 80, record.getNameKm()));
        return mapper.genre(genres.saveAndFlush(record));
    }

    @Transactional
    @Override
    public GenreResponse deleteGenre(long id) {
        media.lock();
        var genre = genres.findById(id).orElseThrow(CatalogServiceImpl::missing);
        media.queuePath(genre.getImage(), null);
        var deleted = mapper.genre(genre);
        genres.delete(genre);
        return deleted;
    }

    @Override
    public PaginationResponse<AdResponse> searchAds(AdFilter filter) {
        return pagination.toPaginationResponse(repository.searchAds(filter));
    }

    @Override
    public AdsSettingsResponse settings() {
        return new AdsSettingsResponse(settings.findById("ads.enabled").map(value -> Boolean.parseBoolean(value.getValue())).orElse(false));
    }

    @Override
    @Transactional
    public AdsSettingsResponse updateSettings(AdsSettingsRequest request) {
        boolean enabled = Boolean.TRUE.equals(request.enabled());
        settings.findById("ads.enabled").orElseThrow(CatalogServiceImpl::missing).setValue(Boolean.toString(enabled));
        return new AdsSettingsResponse(enabled);
    }

    @Transactional
    @Override
    public AdResponse createAd(Ad ad) {
        return mapper.ad(saveAd(null, ad));
    }

    @Transactional
    @Override
    public AdResponse updateAd(long id, Ad ad) {
        return mapper.ad(saveAd(id, ad));
    }

    private com.movie.features.catalog.models.Ad saveAd(Long id, Ad request) {
        media.lock();
        String placement = required(request.placement(), 10);
        if (!List.of("header", "sidebar", "inline").contains(placement)) throw bad("Invalid placement");
        var record = id == null ? new com.movie.features.catalog.models.Ad() : ads.findById(id).orElseThrow(CatalogServiceImpl::missing);
        String banner = media.asset(request.banner(), "advertisements");
        media.queuePath(record.getBanner(), banner);
        record.setTitle(required(request.title(), 150));
        record.setTitleKm(translated(request.title_km(), 150, record.getTitleKm()));
        record.setSlotId(required(request.slot_id(), 100));
        record.setPlacement(placement);
        record.setBanner(banner);
        record.setScriptUrl(https(request.script_url()));
        record.setTargetUrl(https(request.target_url()));
        record.setEnabled(request.enabled());
        return ads.saveAndFlush(record);
    }

    @Transactional
    @Override
    public AdResponse deleteAd(long id) {
        media.lock();
        var ad = ads.findById(id).orElseThrow(CatalogServiceImpl::missing);
        media.queuePath(ad.getBanner(), null);
        var deleted = mapper.ad(ad);
        ads.delete(ad);
        return deleted;
    }

    private static String https(String value) {
        value = optional(value);
        if (value != null) safeUri(value);
        return value;
    }

    private static URI safeUri(String value) {
        try {
            var uri = URI.create(value);
            if (value.length() <= 2048 && "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null) return uri;
        } catch (IllegalArgumentException ignored) {
            // Invalid URL is handled below.
        }
        throw bad("Enter a valid HTTPS URL");
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String required(String value, int max) {
        value = optional(value);
        if (value == null || value.length() > max) throw bad("Required text exceeds its allowed length or is missing");
        return value;
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static void changed(int count) {
        if (count == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
