package com.movie.shared.constant;

import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class VideoConstants {
    public static final String DAILYMOTION = "DAILYMOTION";
    public static final String RUMBLE = "RUMBLE";
    public static final String PEERTUBE = "PEERTUBE";
    public static final String DAILYMOTION_VIDEO_URL = "https://www.dailymotion.com/video/";
    public static final String PEERTUBE_VIDEO_API = "/api/v1/videos/";
    public static final String PEERTUBE_EMBED_PATH = "/videos/embed/";
    public static final String PEERTUBE_WATCH_PATH = "/w/";
    public static final String NO_INSTANCE_CONFIGURED = "no_instance_configured";
    public static final String DAILYMOTION_API = "https://api.dailymotion.com";
    public static final Pattern DAILYMOTION_ID = Pattern.compile("[A-Za-z0-9]{5,12}");
    public static final Pattern DAILYMOTION_PROFILE_ID = Pattern.compile("[A-Za-z0-9_-]{2,64}");
    public static final Pattern DAILYMOTION_PLAYER_ID = Pattern.compile("[A-Za-z0-9]{3,40}");
    public static final Pattern DAILYMOTION_SHORT_PATH = Pattern.compile("/" + DAILYMOTION_ID);
    public static final Pattern DAILYMOTION_PATH =
            Pattern.compile("^/(?:embed/)?video/(" + DAILYMOTION_ID + ")(?:_[^/]*)?/?$");
    public static final Pattern RUMBLE_ID = Pattern.compile("v[a-z0-9]{3,12}");
    public static final Pattern RUMBLE_EMBED_PATH =
            Pattern.compile("^/embed/(" + RUMBLE_ID + ")/?$");
    public static final Pattern RUMBLE_PAGE_PATH = Pattern.compile("^/v[a-z0-9]+-.*\\.html$");
    public static final Pattern PEERTUBE_PATH =
            Pattern.compile("^/(?:w|videos/watch|videos/embed)/([A-Za-z0-9-]{8,40})/?$");
    public static final Pattern PLAYBACK_ERROR_CODE = Pattern.compile("[a-z_]{1,40}");
    public static final Set<String> PLAYBACK_EVENTS =
            Set.of("ready", "playing", "error", "failover", "unavailable");
    public static final Map<String, String> VIDEO_EXTENSIONS =
            Map.of(
                    "video/mp4",
                    "mp4",
                    "video/webm",
                    "webm",
                    "video/quicktime",
                    "mov",
                    "video/x-matroska",
                    "mkv");

    private VideoConstants() {}
}
