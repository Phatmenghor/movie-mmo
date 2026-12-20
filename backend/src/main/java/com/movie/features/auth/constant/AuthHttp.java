package com.movie.features.auth.constant;

public final class AuthHttp {
    public static final String PATH = "/api/v1/auth";
    public static final String REFRESH_COOKIE = "sm-refresh";
    public static final String REQUEST_MARKER = "X-Requested-With";
    public static final String REQUEST_MARKER_VALUE = "ShadowMovies";
    public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    public static final String SESSION_EXPIRED = "SESSION_EXPIRED";
    public static final String SIGNED_IN = "SIGNED_IN";
    public static final String SIGNED_OUT = "SIGNED_OUT";
    public static final String SESSION_REFRESHED = "SESSION_REFRESHED";

    private AuthHttp() {}
}
