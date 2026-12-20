package com.movie.shared.component;

import static com.movie.shared.constant.VideoConstants.*;

import com.movie.features.video.dto.Parsed;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetAddress;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;

public final class VideoUrls {
    private VideoUrls() {}

    public static Parsed parse(String provider, String input, Set<String> peertubeOrigins) {
        String value = input == null ? "" : input.strip();
        if (value.isEmpty() || value.length() > 2048) throw bad("Enter a video URL or ID");
        if (value.contains("<")
                || value.contains(">")
                || value.chars().anyMatch(Character::isWhitespace)) {
            throw bad("Paste only the video URL or ID, not embed HTML");
        }
        return switch (provider == null ? "" : provider) {
            case DAILYMOTION -> dailymotion(value);
            case RUMBLE -> rumble(value);
            case PEERTUBE -> peertube(value, peertubeOrigins);
            default -> throw bad("Unsupported video provider");
        };
    }

    private static Parsed dailymotion(String value) {
        String id = null;
        if (DAILYMOTION_ID.matcher(value).matches()) id = value;
        else {
            URI uri = https(value);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host.equals("dai.ly") && DAILYMOTION_SHORT_PATH.matcher(path).matches())
                id = path.substring(1);
            else if (host.equals("dailymotion.com") || host.equals("www.dailymotion.com")) {
                Matcher match = DAILYMOTION_PATH.matcher(path);
                if (match.matches()) id = match.group(1);
            } else if (host.equals("geo.dailymotion.com") && path.equals("/player.html")) {
                String candidate = queryParam(uri, "video");
                if (candidate != null && DAILYMOTION_ID.matcher(candidate).matches())
                    id = candidate;
            }
        }
        if (id == null) throw bad("Enter a Dailymotion video URL or ID");
        return new Parsed(
                DAILYMOTION,
                id,
                "https://www.dailymotion.com/embed/video/" + id,
                DAILYMOTION_VIDEO_URL + id);
    }

    private static Parsed rumble(String value) {
        String id = null;
        if (RUMBLE_ID.matcher(value).matches()) id = value;
        else {
            URI uri = https(value);
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host.equals("rumble.com") || host.equals("www.rumble.com")) {
                Matcher match = RUMBLE_EMBED_PATH.matcher(path);
                if (match.matches()) id = match.group(1);
                else if (RUMBLE_PAGE_PATH.matcher(path).matches()) {
                    throw bad(
                            "Use the Rumble embed URL (Share → Embed → the rumble.com/embed/…"
                                    + " link), not the page URL");
                }
            }
        }
        if (id == null) throw bad("Enter a Rumble embed URL or embed ID");
        return new Parsed(
                RUMBLE,
                id,
                "https://rumble.com/embed/" + id + "/",
                "https://rumble.com/embed/" + id + "/");
    }

    private static Parsed peertube(String value, Set<String> origins) {
        URI uri = https(value);
        String origin = origin(uri);
        if (!origins.contains(origin))
            throw bad(
                    "This PeerTube instance is not approved. Add "
                            + origin
                            + " in Provider settings first");
        Matcher match = PEERTUBE_PATH.matcher(uri.getPath() == null ? "" : uri.getPath());
        if (!match.matches()) throw bad("Enter a PeerTube video URL (…/w/ID or …/videos/watch/ID)");
        String id = match.group(1);
        return new Parsed(
                PEERTUBE, id, origin + PEERTUBE_EMBED_PATH + id, origin + PEERTUBE_WATCH_PATH + id);
    }

    private static String origin(URI uri) {
        int port = uri.getPort();
        return "https://"
                + uri.getHost().toLowerCase(Locale.ROOT)
                + (port != -1 && port != 443 ? ":" + port : "");
    }

    /**
     * Validates and normalizes an approved PeerTube origin: https, public DNS-style hostname, no
     * path, no credentials.
     */
    public static String normalizeOrigin(String value) {
        URI uri = https(value == null ? "" : value.strip());
        if (uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || !(uri.getPath() == null
                        || uri.getPath().isEmpty()
                        || uri.getPath().equals("/"))) {
            throw bad("Use only the instance origin, for example https://peertube.example.org");
        }
        return origin(uri);
    }

    public static URI https(String value) {
        try {
            var uri = URI.create(value);
            if (value.length() <= 2048
                    && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && publicHostname(uri.getHost())) return uri;
        } catch (IllegalArgumentException ignored) {
            // handled below
        }
        throw bad("Enter a valid HTTPS URL with a public hostname");
    }

    public static boolean publicHostname(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if (h.contains(":")
                || h.startsWith("[")
                || h.matches("[0-9.]+")
                || !h.contains(".")
                || h.equals("localhost")) return false;
        return !(h.endsWith(".local")
                || h.endsWith(".localhost")
                || h.endsWith(".internal")
                || h.endsWith(".lan")
                || h.endsWith(".home"));
    }

    public static boolean privateAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) return true;
        byte[] b = address.getAddress();
        if (b.length == 4) {
            int first = b[0] & 0xff;
            return first == 0 || first >= 240 || (first == 100 && (b[1] & 0xc0) == 64);
        }
        return (b[0] & 0xfe) == 0xfc;
    }

    private static String queryParam(URI uri, String name) {
        if (uri.getRawQuery() == null) return null;
        for (String part : uri.getRawQuery().split("&")) {
            if (part.startsWith(name + "=")) return part.substring(name.length() + 1);
        }
        return null;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
