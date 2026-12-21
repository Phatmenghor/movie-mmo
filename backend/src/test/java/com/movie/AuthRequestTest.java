package com.movie;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.auth.dto.request.ProfileUpdate;
import com.movie.features.auth.dto.request.UserCreate;
import com.movie.features.auth.dto.request.UserUpdate;
import com.movie.security.LoginLimiter;
import com.movie.shared.component.AuthRequestPolicy;
import com.movie.shared.constant.AuthHttp;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

class AuthRequestTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final AuthRequestPolicy policy = new AuthRequestPolicy(new LoginLimiter(null));

    @ParameterizedTest
    @ValueSource(strings = {"https://client.example", "http://localhost:5173", "null"})
    @NullSource
    void acceptsAnyOriginWithRequestMarker(String origin) {
        var request = new MockHttpServletRequest();
        if (origin != null) request.addHeader(HttpHeaders.ORIGIN, origin);
        request.addHeader(AuthHttp.REQUEST_MARKER, AuthHttp.REQUEST_MARKER_VALUE);

        assertDoesNotThrow(() -> policy.checkOrigin(request));
    }

    @Test
    void requiresRequestMarker() {
        var request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ORIGIN, "https://client.example");

        var error = assertThrows(ResponseStatusException.class, () -> policy.checkOrigin(request));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @ParameterizedTest
    @CsvSource({"true,http,true", "false,HTTPS,true", "false,http,false", "false,,false"})
    void detectsSecureRequests(boolean secure, String forwardedProto, boolean expected) {
        var request = new MockHttpServletRequest();
        request.setSecure(secure);
        if (forwardedProto != null) request.addHeader("X-Forwarded-Proto", forwardedProto);

        assertEquals(expected, policy.secureCookie(request));
    }

    @Test
    void bindsSharedAndRequestSpecificFields() throws Exception {
        var profile =
                json.createObjectNode()
                        .put("displayName", "Taylor")
                        .put("description", "Bio")
                        .put("phoneNumber", "+855 12345")
                        .put("birthDate", "1990-05-12");
        var birthDate = LocalDate.of(1990, 5, 12);

        var createJson =
                profile.deepCopy()
                        .put("email", "taylor@example.com")
                        .put("password", "example-password")
                        .put("role", "ADMIN");
        var create = json.treeToValue(createJson, UserCreate.class);
        assertEquals(
                new UserCreate(
                        "taylor@example.com",
                        "Taylor",
                        "example-password",
                        "ADMIN",
                        "Bio",
                        "+855 12345",
                        birthDate),
                create);
        assertFalse(create.toString().contains("example-password"));

        var updateJson = profile.deepCopy().put("role", "ADMIN").put("status", "ACTIVE");
        assertEquals(
                new UserUpdate("Taylor", "ADMIN", "ACTIVE", "Bio", "+855 12345", birthDate),
                json.treeToValue(updateJson, UserUpdate.class));

        var profileJson = profile.deepCopy().put("avatarUrl", "/avatar").put("coverUrl", "/cover");
        assertEquals(
                new ProfileUpdate("Taylor", "/avatar", "/cover", "Bio", "+855 12345", birthDate),
                json.treeToValue(profileJson, ProfileUpdate.class));
    }

    @Test
    void validatesSharedAndRequestSpecificFields() throws Exception {
        var profile =
                json.createObjectNode()
                        .put("description", "x".repeat(501))
                        .put("phoneNumber", "x".repeat(31))
                        .put("birthDate", LocalDate.now().plusYears(1).toString());

        var create =
                json.treeToValue(
                        profile.deepCopy()
                                .put("displayName", "Taylor")
                                .put("password", "example-password")
                                .put("role", "ADMIN"),
                        UserCreate.class);
        var update =
                json.treeToValue(profile.deepCopy().put("status", "INVALID"), UserUpdate.class);
        var profileUpdate =
                json.treeToValue(
                        profile.deepCopy().put("avatarUrl", "x".repeat(151)), ProfileUpdate.class);

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertEquals(
                    Set.of("description", "phoneNumber", "birthDate", "email"),
                    paths(validator.validate(create)));
            assertEquals(
                    Set.of("description", "phoneNumber", "birthDate", "status"),
                    paths(validator.validate(update)));
            assertEquals(
                    Set.of("description", "phoneNumber", "birthDate", "avatarUrl"),
                    paths(validator.validate(profileUpdate)));
            assertTrue(validator.validate(json.readValue("{}", UserUpdate.class)).isEmpty());
            assertTrue(validator.validate(json.readValue("{}", ProfileUpdate.class)).isEmpty());
        }
    }

    private static Set<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        return violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
