package com.movie;

import static org.junit.jupiter.api.Assertions.*;

import com.movie.shared.security.Security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

class CatalogTest {
    private static final java.util.Set<String> PEERTUBE =
            java.util.Set.of("https://peertube.example.org");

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
        var signer = new com.movie.shared.security.jwt.JWTGenerator();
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
