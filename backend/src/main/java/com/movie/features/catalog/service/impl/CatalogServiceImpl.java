package com.movie.features.catalog.service.impl;

import com.movie.features.catalog.dto.filter.AdFilter;
import com.movie.features.catalog.dto.filter.CatalogFilter;
import com.movie.features.catalog.dto.filter.MovieFilter;
import com.movie.features.catalog.dto.request.Ad;
import com.movie.features.catalog.dto.request.AdsSettingsRequest;
import com.movie.features.catalog.dto.request.Genre;
import com.movie.features.catalog.dto.request.Movie;
import com.movie.features.catalog.dto.response.AdResponse;
import com.movie.features.catalog.dto.response.AdsSettingsResponse;
import com.movie.features.catalog.dto.response.GenreResponse;
import com.movie.features.catalog.dto.response.MovieResponse;
import com.movie.features.catalog.mapper.CatalogMapper;
import com.movie.features.catalog.repository.AdRepository;
import com.movie.features.catalog.repository.CatalogRepository;
import com.movie.features.catalog.repository.CatalogSettingRepository;
import com.movie.features.catalog.repository.GenreRepository;
import com.movie.features.catalog.repository.MovieRepository;
import com.movie.features.catalog.service.CatalogService;
import com.movie.features.media.service.MediaReferences;
import com.movie.features.video.repository.VideoRepository;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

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
        var record =
                id == null
                        ? new com.movie.features.catalog.models.Movie()
                        : movies.findById(id).orElseThrow(CatalogServiceImpl::missing);
        String poster = media.asset(request.getPoster(), "posters");
        String backdrop = media.asset(request.getBackdrop(), "banners");
        String thumbnail = media.asset(request.getThumbnail(), "thumbnails");
        if (request.getRelease_year() == null
                || request.getRelease_year() < 1888
                || request.getRelease_year() > 2200
                || request.getRating() == null
                || request.getRating().compareTo(BigDecimal.ZERO) < 0
                || request.getRating().compareTo(BigDecimal.TEN) > 0)
            throw bad("Check release year and rating");
        if (request.isPublished() && id == null)
            throw bad("Save the movie as a draft, add a video source, then publish it");
        if (request.isPublished() && !record.isPublished() && !videos.hasEnabledSources(id))
            throw bad("Add at least one video source before publishing");
        media.queuePath(record.getPoster(), poster);
        media.queuePath(record.getBackdrop(), backdrop);
        media.queuePath(record.getThumbnail(), thumbnail);
        var genre =
                request.getGenre_id() == null
                        ? null
                        : genres.getReferenceById(request.getGenre_id());
        mapper.updateMovie(
                request,
                required(request.getTitle(), 200),
                required(request.getSynopsis(), 12000),
                genre,
                poster,
                backdrop,
                thumbnail,
                translated(request.getTitle_km(), 200, record.getTitleKm()),
                translated(request.getSynopsis_km(), 12000, record.getSynopsisKm()),
                translated(request.getSummary_en(), 1000, record.getSummaryEn()),
                translated(request.getSummary_km(), 1000, record.getSummaryKm()),
                record);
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

    private static String translated(String value, int max, String previous) {
        return value == null ? previous : translated(value, max);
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
        String image = record.getImage();
        if (request.getImage() != null) {
            image = media.asset(request.getImage(), "genres");
            media.queuePath(record.getImage(), image);
        }
        mapper.updateGenre(
                required(request.getName(), 80),
                translated(request.getName_km(), 80, record.getNameKm()),
                image,
                record);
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
        return new AdsSettingsResponse(
                settings.findById("ads.enabled")
                        .map(value -> Boolean.parseBoolean(value.getValue()))
                        .orElse(false));
    }

    @Override
    @Transactional
    public AdsSettingsResponse updateSettings(AdsSettingsRequest request) {
        boolean enabled = Boolean.TRUE.equals(request.getEnabled());
        settings.findById("ads.enabled")
                .orElseThrow(CatalogServiceImpl::missing)
                .setValue(Boolean.toString(enabled));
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
        String placement = required(request.getPlacement(), 10);
        if (!List.of("header", "sidebar", "inline").contains(placement))
            throw bad("Invalid placement");
        var record =
                id == null
                        ? new com.movie.features.catalog.models.Ad()
                        : ads.findById(id).orElseThrow(CatalogServiceImpl::missing);
        String banner = media.asset(request.getBanner(), "advertisements");
        media.queuePath(record.getBanner(), banner);
        mapper.updateAd(
                required(request.getTitle(), 150),
                translated(request.getTitle_km(), 150, record.getTitleKm()),
                required(request.getSlot_id(), 100),
                placement,
                banner,
                https(request.getScript_url()),
                https(request.getTarget_url()),
                request.isEnabled(),
                record);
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
            if (value.length() <= 2048
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null) return uri;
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
        if (value == null || value.length() > max)
            throw bad("Required text exceeds its allowed length or is missing");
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
