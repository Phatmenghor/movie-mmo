package com.movie;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.masterdata.controller.PublicCatalog;
import com.movie.features.masterdata.dto.filter.MovieQuery;
import com.movie.features.masterdata.dto.request.CategoryRequest;
import com.movie.features.masterdata.dto.response.HomeResponse;
import com.movie.features.masterdata.dto.response.MovieResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.Category;
import com.movie.features.masterdata.models.Movie;
import com.movie.features.masterdata.models.MovieGroup;
import com.movie.features.masterdata.models.MovieType;
import com.movie.features.masterdata.repository.MovieRepository;
import com.movie.features.masterdata.service.impl.CatalogServiceImpl;
import com.movie.security.Security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import jakarta.validation.Validation;

import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

class CatalogTest {
    private static final java.util.Set<String> PEERTUBE =
            java.util.Set.of("https://peertube.example.org");

    @Test
    void publicAdRoutesHaveNoHandlers() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new PublicCatalog(null)).build();

        assertEquals(404, mvc.perform(get("/api/v1/ads")).andReturn().getResponse().getStatus());
        for (String event : List.of("impression", "click")) {
            var response = mvc.perform(post("/api/v1/ads/1/" + event)).andReturn().getResponse();
            assertEquals(404, response.getStatus());
        }
    }

    @Test
    void homeResponseContainsOnlyMovieLists() {
        var home = new HomeResponse(List.of(), List.of(), List.of(), List.of());
        var payload = new ObjectMapper().valueToTree(home);
        var fields = new HashSet<String>();
        payload.fieldNames().forEachRemaining(fields::add);

        assertEquals(Set.of("featured", "trending", "latest", "top"), fields);
        payload.forEach(section -> assertTrue(section.isArray()));
    }

    @Test
    void movieAssociationFiltersBypassTheUnfilteredMovieCache() {
        assertTrue(new MovieQuery(null, null, null, null, null, null).firstUnfilteredPage());
        for (var query :
                List.of(
                        new MovieQuery(null, 1L, null, null, null, null),
                        new MovieQuery(null, null, 1L, null, null, null),
                        new MovieQuery(null, null, null, 1L, null, null))) {
            assertFalse(query.firstUnfilteredPage());
        }
    }

    @Test
    void categoryRequestValidatesStatusAndImageLength() {
        try (var validation = Validation.buildDefaultValidatorFactory()) {
            var validator = validation.getValidator();
            var request = new CategoryRequest();
            request.setName("Science Fiction");
            assertTrue(validator.validate(request).isEmpty());

            request.setStatus("HIDDEN");
            request.setImage_url("x".repeat(256));
            var invalidFields =
                    validator.validate(request).stream()
                            .map(violation -> violation.getPropertyPath().toString())
                            .collect(java.util.stream.Collectors.toSet());
            assertEquals(Set.of("status", "image_url"), invalidFields);
        }
    }

    @Test
    void movieAssociationsUseNumericNullableForeignKeys() {
        var registry =
                new StandardServiceRegistryBuilder()
                        .applySetting(
                                "hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                        .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                        .build();
        try {
            var metadata =
                    new MetadataSources(registry)
                            .addAnnotatedClasses(
                                    Movie.class, Category.class, MovieType.class, MovieGroup.class)
                            .buildMetadata();
            try (var factory = metadata.buildSessionFactory()) {
                for (var type :
                        List.of(Movie.class, Category.class, MovieType.class, MovieGroup.class)) {
                    var mapping = metadata.getEntityBinding(type.getName());
                    assertEquals(
                            "public_id", mapping.getIdentifier().getColumns().getFirst().getName());
                    assertEquals(
                            "id",
                            mapping.getProperty("catalogId").getColumns().getFirst().getName());
                }
                var movie = metadata.getEntityBinding(Movie.class.getName());
                for (String name : List.of("category", "movieType", "group")) {
                    var property = movie.getProperty(name);
                    var association = (org.hibernate.mapping.ToOne) property.getValue();
                    assertEquals("catalogId", association.getReferencedPropertyName());
                    assertTrue(property.isOptional(), name);
                    assertTrue(property.getColumns().getFirst().isNullable(), name);
                }
                assertNotNull(factory.getMetamodel().entity(Movie.class));
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    @Test
    void movieCanBeCreatedWithoutAssociationsAndUpdatedToClearThem() throws Exception {
        var request =
                new ObjectMapper()
                        .readValue(
                                """
                                {
                                  "title": "Example Movie",
                                  "rating": 7.5,
                                  "category_id": null,
                                  "movie_type_id": null,
                                  "group_id": null
                                }
                                """,
                                com.movie.features.masterdata.dto.request.Movie.class);
        try (var validation = Validation.buildDefaultValidatorFactory()) {
            assertTrue(validation.getValidator().validate(request).isEmpty());
        }

        var saved = new AtomicReference<Movie>();
        var publicId = UUID.randomUUID();
        var movies =
                stub(
                        MovieRepository.class,
                        (proxy, method, args) ->
                                switch (method.getName()) {
                                    case "findByCatalogIdAndIsDeletedFalse" ->
                                            Optional.ofNullable(saved.get())
                                                    .filter(
                                                            movie ->
                                                                    movie.getCatalogId()
                                                                            .equals(args[0]))
                                                    .filter(movie -> !movie.getIsDeleted());
                                    case "saveAndFlush" -> {
                                        Movie movie = (Movie) args[0];
                                        movie.setId(publicId);
                                        movie.setCatalogId(1L);
                                        saved.set(movie);
                                        yield movie;
                                    }
                                    default -> throw new AssertionError(method);
                                });
        var service =
                new CatalogServiceImpl(
                        movies,
                        null,
                        null,
                        null,
                        null,
                        Mappers.getMapper(CatalogMapper.class),
                        null);

        var created = service.createMovie(request);
        assertEquals(1L, created.getId());
        assertEquals(publicId, created.getPublic_id());
        assertEquals("Example Movie", created.getTitle());
        assertEquals(new java.math.BigDecimal("7.5"), created.getRating());

        var fields = new HashSet<String>();
        new ObjectMapper().valueToTree(created).fieldNames().forEachRemaining(fields::add);
        assertEquals(
                Set.of(
                        "id",
                        "public_id",
                        "title",
                        "rating",
                        "category_id",
                        "category",
                        "category_km",
                        "movie_type_id",
                        "movie_type",
                        "movie_type_km",
                        "group_id",
                        "group",
                        "group_km"),
                fields);
        assertNoMovieAssociations(created, saved.get());

        var category = new Category();
        category.setCatalogId(10L);
        var movieType = new MovieType();
        movieType.setCatalogId(20L);
        var group = new MovieGroup();
        group.setCatalogId(30L);
        saved.get().setCategory(category);
        saved.get().setMovieType(movieType);
        saved.get().setGroup(group);

        var updated = service.updateMovie(created.getId(), request);
        assertEquals(created.getId(), updated.getId());
        assertEquals(created.getPublic_id(), updated.getPublic_id());
        assertNoMovieAssociations(updated, saved.get());

        assertEquals(created.getId(), service.deleteMovie(created.getId()).getId());
        assertTrue(saved.get().getIsDeleted());
        assertNotNull(saved.get().getDeletedAt());
        var missing =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.updateMovie(created.getId(), request));
        assertEquals(404, missing.getStatusCode().value());
    }

    private static void assertNoMovieAssociations(MovieResponse response, Movie movie) {
        assertAll(
                () -> assertNull(response.getCategory_id()),
                () -> assertNull(response.getMovie_type_id()),
                () -> assertNull(response.getGroup_id()),
                () -> assertNull(movie.getCategory()),
                () -> assertNull(movie.getMovieType()),
                () -> assertNull(movie.getGroup()));
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(
                Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    @Test
    void dailymotionUrlsNormalizeToTrustedEmbeds() {
        for (String input :
                List.of(
                        "x8abcde",
                        "https://www.dailymotion.com/video/x8abcde",
                        "https://dailymotion.com/video/x8abcde_some-title_news",
                        "https://dai.ly/x8abcde",
                        "https://www.dailymotion.com/embed/video/x8abcde",
                        "https://geo.dailymotion.com/player.html?video=x8abcde")) {
            var parsed =
                    com.movie.features.video.service.impl.VideoServiceImpl.parse(
                            "DAILYMOTION", input, PEERTUBE);
            assertEquals("x8abcde", parsed.getExternalId(), input);
            assertEquals("https://www.dailymotion.com/embed/video/x8abcde", parsed.getEmbedUrl());
        }
        for (String input :
                List.of(
                        "https://dailymotion.com.evil.example/video/x8abcde",
                        "http://www.dailymotion.com/video/x8abcde",
                        "https://www.dailymotion.com@evil.example/video/x8abcde",
                        "javascript:alert(1)",
                        "https://www.dailymotion.com/video/x8/../../a",
                        "<iframe src=\"https://www.dailymotion.com/embed/video/x8abcde\"></iframe>",
                        "https://127.0.0.1/video/x8abcde",
                        "")) {
            assertThrows(
                    ResponseStatusException.class,
                    () ->
                            com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                    "DAILYMOTION", input, PEERTUBE),
                    input);
        }
    }

    @Test
    void rumbleAcceptsEmbedUrlsAndRejectsPagesAndOtherHosts() {
        for (String input :
                List.of(
                        "v5abc12",
                        "https://rumble.com/embed/v5abc12/",
                        "https://rumble.com/embed/v5abc12",
                        "https://www.rumble.com/embed/v5abc12/")) {
            var parsed =
                    com.movie.features.video.service.impl.VideoServiceImpl.parse(
                            "RUMBLE", input, PEERTUBE);
            assertEquals("https://rumble.com/embed/v5abc12/", parsed.getEmbedUrl(), input);
        }
        var page =
                assertThrows(
                        ResponseStatusException.class,
                        () ->
                                com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                        "RUMBLE",
                                        "https://rumble.com/v5abc12-my-movie.html",
                                        PEERTUBE));
        assertTrue(page.getReason().contains("embed"));
        for (String input :
                List.of(
                        "https://rumble.com.evil.example/embed/v5abc12/",
                        "https://rumble.com/embed/../x/",
                        "https://evil.example/embed/v5abc12/")) {
            assertThrows(
                    ResponseStatusException.class,
                    () ->
                            com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                    "RUMBLE", input, PEERTUBE),
                    input);
        }
    }

    @Test
    void peertubeRequiresApprovedOriginAndBuildsEmbedFromTheOrigin() {
        String id = "52a10666-3a18-4e73-93da-e8d3c12c305a";
        for (String input :
                List.of(
                        "https://peertube.example.org/w/" + id,
                        "https://PeerTube.Example.org/videos/watch/" + id,
                        "https://peertube.example.org/videos/embed/" + id,
                        "https://peertube.example.org:443/w/" + id)) {
            var parsed =
                    com.movie.features.video.service.impl.VideoServiceImpl.parse(
                            "PEERTUBE", input, PEERTUBE);
            assertEquals(
                    "https://peertube.example.org/videos/embed/" + id, parsed.getEmbedUrl(), input);
        }
        for (String input :
                List.of(
                        "https://other.example.org/w/" + id,
                        "https://peertube.example.org.evil.example/w/" + id,
                        "https://peertube.example.org:8443/w/" + id,
                        "http://peertube.example.org/w/" + id,
                        "https://127.0.0.1/w/" + id,
                        "https://peertube.example.org/w/p/" + id,
                        id)) {
            assertThrows(
                    ResponseStatusException.class,
                    () ->
                            com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                    "PEERTUBE", input, PEERTUBE),
                    input);
        }
    }

    @Test
    void unsupportedProvidersAreRejected() {
        for (String provider : List.of("YOUTUBE", "LOCAL_STORAGE", "VIMEO", "", "dailymotion")) {
            assertThrows(
                    ResponseStatusException.class,
                    () ->
                            com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                    provider,
                                    "https://www.youtube.com/watch?v=aqz-KE-bpKQ",
                                    PEERTUBE),
                    provider);
        }
        assertThrows(
                ResponseStatusException.class,
                () ->
                        com.movie.features.video.service.impl.VideoServiceImpl.parse(
                                null, "x8abcde", PEERTUBE));
    }

    @Test
    void approvedOriginsMustBePublicHttpsOrigins() {
        assertEquals(
                "https://peertube.example.org",
                com.movie.features.video.service.impl.VideoServiceImpl.normalizeOrigin(
                        "https://PeerTube.example.org/"));
        assertEquals(
                "https://p.example.org:8443",
                com.movie.features.video.service.impl.VideoServiceImpl.normalizeOrigin(
                        "https://p.example.org:8443"));
        for (String input :
                List.of(
                        "http://peertube.example.org",
                        "https://localhost",
                        "https://127.0.0.1",
                        "https://[::1]",
                        "https://10.0.0.5",
                        "https://intranet.local",
                        "https://printer.internal",
                        "https://user:pw@peertube.example.org",
                        "https://peertube.example.org/path",
                        "https://peertube.example.org/?x=1",
                        "ftp://peertube.example.org",
                        "peertube.example.org",
                        "")) {
            assertThrows(
                    ResponseStatusException.class,
                    () ->
                            com.movie.features.video.service.impl.VideoServiceImpl.normalizeOrigin(
                                    input),
                    input);
        }
    }

    @Test
    void privateAddressesAreBlockedForOutboundRequests() throws Exception {
        for (String ip :
                List.of(
                        "127.0.0.1",
                        "10.1.2.3",
                        "172.16.0.1",
                        "192.168.1.1",
                        "169.254.169.254",
                        "100.64.0.1",
                        "0.0.0.0",
                        "::1",
                        "fc00::1",
                        "fe80::1",
                        "224.0.0.1",
                        "255.255.255.255")) {
            assertTrue(
                    com.movie.features.video.service.impl.VideoServiceImpl.privateAddress(
                            java.net.InetAddress.getByName(ip)),
                    ip);
        }
        for (String ip : List.of("8.8.8.8", "1.1.1.1", "93.184.216.34", "2606:4700:4700::1111")) {
            assertFalse(
                    com.movie.features.video.service.impl.VideoServiceImpl.privateAddress(
                            java.net.InetAddress.getByName(ip)),
                    ip);
        }
    }

    @Test
    void accessTokenUsesTheReferenceClaimsAndShadowMoviesIssuer() {
        String secret = "a".repeat(64);
        var signer = new com.movie.security.jwt.JWTGenerator();
        try {
            var key = signer.getClass().getDeclaredField("jwtSecret");
            key.setAccessible(true);
            key.set(signer, secret);
            var ttl = signer.getClass().getDeclaredField("jwtExpiration");
            ttl.setAccessible(true);
            ttl.set(signer, 300000L);
            var init = signer.getClass().getDeclaredMethod("init");
            init.setAccessible(true);
            init.invoke(signer);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
        String session = java.util.UUID.randomUUID().toString();
        var token = signer.generateAccessToken("1", "tester@movie.local", "ADMIN", session);
        var claims =
                Jwts.parser()
                        .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                        .requireIssuer("shadowmovies")
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();
        assertEquals("1", claims.get("userId", String.class));
        assertEquals(session, claims.get("sid", String.class));
        assertEquals("access", claims.get("type", String.class));
    }

    @Test
    void passwordsRequireSixCharactersAndFitTheBcryptByteLimit() {
        assertFalse(Security.validPassword("abcde"));
        assertTrue(Security.validPassword("abcdef"));
        assertFalse(Security.validPassword("😀".repeat(5)));
        assertTrue(Security.validPassword("😀".repeat(6)));
        assertTrue(Security.validPassword("界".repeat(24)));
        assertFalse(Security.validPassword("界".repeat(25)));
    }
}
