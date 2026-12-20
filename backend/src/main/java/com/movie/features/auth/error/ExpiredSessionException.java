package com.movie.features.auth.error;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.server.ResponseStatusException;

public final class ExpiredSessionException extends ResponseStatusException {
    private final HttpHeaders headers;

    public ExpiredSessionException(ResponseCookie expiredCookie) {
        super(HttpStatus.UNAUTHORIZED);
        var responseHeaders = new HttpHeaders();
        responseHeaders.set(HttpHeaders.SET_COOKIE, expiredCookie.toString());
        this.headers = HttpHeaders.readOnlyHttpHeaders(responseHeaders);
    }

    @Override
    public HttpHeaders getHeaders() {
        return headers;
    }
}
