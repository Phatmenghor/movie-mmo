package com.movie;

import static org.junit.jupiter.api.Assertions.*;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class CatalogTest {
    private static final java.util.Set<String> PEERTUBE = java.util.Set.of("https://peertube.example.org");

    @Test
    void dailymotionUrlsNormalizeToTrustedEmbeds() {
        for (String input : List.of("x8abcde", "https://www.dailymotion.com/video/x8abcde", "https://dailymotion.com/video/x8abcde_some-title_news",
                "https://dai.ly/x8abcde", "https://www.dailymotion.com/embed/video/x8abcde", "https://geo.dailymotion.com/player.html?video=x8abcde")) {
            var parsed = Video.parse("DAILYMOTION", input, PEERTUBE);
            assertEquals("x8abcde", parsed.externalId(), input);
            assertEquals("https://www.dailymotion.com/embed/video/x8abcde", parsed.embedUrl());
        }
        for (String input : List.of("https://dailymotion.com.evil.example/video/x8abcde", "http://www.dailymotion.com/video/x8abcde",
                "https://www.dailymotion.com@evil.example/video/x8abcde", "javascript:alert(1)", "https://www.dailymotion.com/video/x8/../../a",
                "<iframe src=\"https://www.dailymotion.com/embed/video/x8abcde\"></iframe>", "https://127.0.0.1/video/x8abcde", "")) {
            assertThrows(ResponseStatusException.class, () -> Video.parse("DAILYMOTION", input, PEERTUBE), input);
        }
    }

    @Test
    void rumbleAcceptsEmbedUrlsAndRejectsPagesAndOtherHosts() {
        for (String input : List.of("v5abc12", "https://rumble.com/embed/v5abc12/", "https://rumble.com/embed/v5abc12", "https://www.rumble.com/embed/v5abc12/")) {
            var parsed = Video.parse("RUMBLE", input, PEERTUBE);
            assertEquals("https://rumble.com/embed/v5abc12/", parsed.embedUrl(), input);
        }
        var page = assertThrows(ResponseStatusException.class, () -> Video.parse("RUMBLE", "https://rumble.com/v5abc12-my-movie.html", PEERTUBE));
        assertTrue(page.getReason().contains("embed"));
        for (String input : List.of("https://rumble.com.evil.example/embed/v5abc12/", "https://rumble.com/embed/../x/", "https://evil.example/embed/v5abc12/")) {
            assertThrows(ResponseStatusException.class, () -> Video.parse("RUMBLE", input, PEERTUBE), input);
        }
    }

    @Test
    void peertubeRequiresApprovedOriginAndBuildsEmbedFromTheOrigin() {
        String id = "52a10666-3a18-4e73-93da-e8d3c12c305a";
        for (String input : List.of("https://peertube.example.org/w/" + id, "https://PeerTube.Example.org/videos/watch/" + id,
                "https://peertube.example.org/videos/embed/" + id, "https://peertube.example.org:443/w/" + id)) {
            var parsed = Video.parse("PEERTUBE", input, PEERTUBE);
            assertEquals("https://peertube.example.org/videos/embed/" + id, parsed.embedUrl(), input);
        }
        for (String input : List.of("https://other.example.org/w/" + id, "https://peertube.example.org.evil.example/w/" + id,
                "https://peertube.example.org:8443/w/" + id, "http://peertube.example.org/w/" + id, "https://127.0.0.1/w/" + id,
                "https://peertube.example.org/w/p/" + id, id)) {
            assertThrows(ResponseStatusException.class, () -> Video.parse("PEERTUBE", input, PEERTUBE), input);
        }
    }

    @Test
    void unsupportedProvidersAreRejected() {
        for (String provider : List.of("YOUTUBE", "LOCAL_STORAGE", "VIMEO", "", "dailymotion")) {
            assertThrows(ResponseStatusException.class, () -> Video.parse(provider, "https://www.youtube.com/watch?v=aqz-KE-bpKQ", PEERTUBE), provider);
        }
        assertThrows(ResponseStatusException.class, () -> Video.parse(null, "x8abcde", PEERTUBE));
    }

    @Test
    void approvedOriginsMustBePublicHttpsOrigins() {
        assertEquals("https://peertube.example.org", Video.normalizeOrigin("https://PeerTube.example.org/"));
        assertEquals("https://p.example.org:8443", Video.normalizeOrigin("https://p.example.org:8443"));
        for (String input : List.of("http://peertube.example.org", "https://localhost", "https://127.0.0.1", "https://[::1]", "https://10.0.0.5",
                "https://intranet.local", "https://printer.internal", "https://user:pw@peertube.example.org", "https://peertube.example.org/path",
                "https://peertube.example.org/?x=1", "ftp://peertube.example.org", "peertube.example.org", "")) {
            assertThrows(ResponseStatusException.class, () -> Video.normalizeOrigin(input), input);
        }
    }

    @Test
    void privateAddressesAreBlockedForOutboundRequests() throws Exception {
        for (String ip : List.of("127.0.0.1", "10.1.2.3", "172.16.0.1", "192.168.1.1", "169.254.169.254", "100.64.0.1", "0.0.0.0", "::1", "fc00::1", "fe80::1", "224.0.0.1", "255.255.255.255")) {
            assertTrue(Video.privateAddress(java.net.InetAddress.getByName(ip)), ip);
        }
        for (String ip : List.of("8.8.8.8", "1.1.1.1", "93.184.216.34", "2606:4700:4700::1111")) {
            assertFalse(Video.privateAddress(java.net.InetAddress.getByName(ip)), ip);
        }
    }

    @Test
    void loginVerifiesPasswordAndIssuesSignedToken() {
        String email = "tester@movie.local";
        String password = "long-test-password";
        String secret = "a".repeat(64);
        var hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12).encode(password);
        var db = new JdbcTemplate() {
            @Override
            public List<Map<String, Object>> queryForList(String sql, Object... args) {
                assertEquals("SELECT * FROM users WHERE email=? AND enabled", sql);
                return email.equals(args[0])
                        ? List.of(Map.of("id", 1L, "email", email, "role", "ADMIN", "password_hash", hash))
                        : List.of();
            }
        };
        var security = new Security(db, secret, "http://localhost:3300");
        var session = security.login("TESTER@movie.local", password);
        assertNotNull(session);
        assertEquals("ADMIN", session.get("role"));
        assertTrue(session.get("token").toString().matches("[\\w-]+\\.[\\w-]+\\.[\\w-]+"));
        var token = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .requireIssuer("movie-streaming").build().parseSignedClaims(session.get("token").toString());
        assertEquals("1", token.getPayload().getSubject());
        assertNull(security.login(email, "invalid-password"));
        assertNull(security.login("guest@movie.local", password));
        assertFalse(Security.validPassword("界".repeat(25)));
    }
}
