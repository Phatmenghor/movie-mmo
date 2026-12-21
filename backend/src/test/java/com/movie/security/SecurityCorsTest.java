package com.movie.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class SecurityCorsTest {
    private final CorsFilter cors = new CorsFilter(new Security().corsConfigurationSource());

    @Test
    void allowsCredentialedPreflightWithCustomMethodAndHeader() throws Exception {
        var request = new MockHttpServletRequest("OPTIONS", "/api/v1/admin/users");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        var origin = "https://client.example";
        request.addHeader(HttpHeaders.ORIGIN, origin);
        request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH");
        request.addHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "X-Client-Header");

        cors.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertEquals(origin, response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        assertEquals("true", response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
        assertEquals("PATCH", response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS));
        assertEquals(
                "X-Client-Header", response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS));
        assertNull(chain.getRequest());
    }

    @Test
    void passesCrossOriginRequestThroughWithCredentialedCorsHeaders() throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/refresh");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        var origin = "http://localhost:5173";
        request.addHeader(HttpHeaders.ORIGIN, origin);

        cors.doFilter(request, response, chain);

        assertEquals(origin, response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
        assertEquals("true", response.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
        assertSame(request, chain.getRequest());
    }
}
