package com.movie;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.exception.ApiErrorController;
import com.movie.exception.ApiErrorHandler;
import com.movie.exception.ApiException;
import com.movie.exception.Errors;
import com.movie.exception.ExpiredSessionException;
import com.movie.shared.constant.HttpErrorCode;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Stream;

class GlobalErrorHandlerTest {
    private static final String PRIVATE_DETAIL = "private exception detail";
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = mvcWith(new Errors());
    }

    @Test
    void reportsBeanValidationFields() throws Exception {
        var body =
                error(
                        jsonRequest(
                                """
                                {"items":[{"name":"","count":1}]}
                                """),
                        400,
                        "VALIDATION_FAILED");
        assertEquals("must not be blank", body.at("/data/fields/items[0].name").asText());
    }

    @Test
    void malformedJsonUsesAProductionSafeResponse() throws Exception {
        var body = error(jsonRequest("{\"private exception detail\":"), 400, "VALIDATION_FAILED");
        assertFalse(body.at("/data").has("fields"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"private exception detail\"", "{}"})
    void reportsInvalidJsonFieldPaths(String value) throws Exception {
        var body =
                error(
                        jsonRequest(
                                """
                                {"items":[{"name":"Valid","count":%s}]}
                                """
                                        .formatted(value)),
                        400,
                        "VALIDATION_FAILED");
        assertEquals("Invalid value", body.at("/data/fields/items[0].count").asText());
    }

    @Test
    void reportsUnknownJsonProperty() throws Exception {
        var body =
                error(
                        jsonRequest(
                                """
                                {"items":[{"name":"Valid","count":1,"extra":true}]}
                                """),
                        400,
                        "VALIDATION_FAILED");
        assertEquals("Invalid value", body.at("/data/fields/items[0].extra").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"param", "header", "cookie"})
    void reportsMissingRequestValues(String name) throws Exception {
        var body = error(get("/" + name), 400, "VALIDATION_FAILED");
        assertEquals("Required", body.at("/data/fields/" + name).asText());
    }

    @Test
    void reportsMissingPathValueAfterConversion() throws Exception {
        var method = TestEndpoints.class.getDeclaredMethod("param", String.class);
        var exception =
                new MissingPathVariableException("id", new MethodParameter(method, 0), true);
        var body = error(throwsError(exception), 400, "VALIDATION_FAILED");
        assertEquals("Required", body.at("/data/fields/id").asText());
    }

    @Test
    void reportsBindExceptionFields() throws Exception {
        var exception = new BindException(new Item("", 1), "item");
        exception.rejectValue("name", "required", "Name is required");
        var body = error(throwsError(exception), 400, "VALIDATION_FAILED");
        assertEquals("Name is required", body.at("/data/fields/name").asText());
    }

    @ParameterizedTest
    @MethodSource("applicationErrors")
    void mapsApplicationFailures(Exception exception, int status, HttpErrorCode code)
            throws Exception {
        var body = error(throwsError(exception), status, code.name());
        assertEquals(code.getMessage(), body.get("message").asText());
    }

    static Stream<Arguments> applicationErrors() {
        return Stream.of(
                Arguments.of(
                        new BadCredentialsException(PRIVATE_DETAIL),
                        401,
                        HttpErrorCode.AUTHENTICATION_REQUIRED),
                Arguments.of(
                        new AccessDeniedException(PRIVATE_DETAIL),
                        403,
                        HttpErrorCode.ACCESS_DENIED),
                Arguments.of(
                        new DataIntegrityViolationException(PRIVATE_DETAIL),
                        409,
                        HttpErrorCode.CONFLICT),
                Arguments.of(
                        new OptimisticLockingFailureException(PRIVATE_DETAIL),
                        409,
                        HttpErrorCode.CONFLICT),
                Arguments.of(
                        new DataAccessResourceFailureException(PRIVATE_DETAIL),
                        503,
                        HttpErrorCode.SERVICE_UNAVAILABLE),
                Arguments.of(
                        new QueryTimeoutException(PRIVATE_DETAIL),
                        503,
                        HttpErrorCode.SERVICE_UNAVAILABLE),
                Arguments.of(
                        new EntityNotFoundException(PRIVATE_DETAIL), 404, HttpErrorCode.NOT_FOUND),
                Arguments.of(
                        new NoSuchElementException(PRIVATE_DETAIL), 404, HttpErrorCode.NOT_FOUND),
                Arguments.of(
                        new IllegalArgumentException(PRIVATE_DETAIL),
                        400,
                        HttpErrorCode.VALIDATION_FAILED),
                Arguments.of(new Exception(PRIVATE_DETAIL), 500, HttpErrorCode.INTERNAL_ERROR),
                Arguments.of(
                        new ResponseStatusException(
                                HttpStatus.INTERNAL_SERVER_ERROR, PRIVATE_DETAIL),
                        500,
                        HttpErrorCode.INTERNAL_ERROR));
    }

    @Test
    void preservesExplicitApiErrorCodeMessageAndFields() throws Exception {
        var exception =
                new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_SELECTION",
                        "Choose an item",
                        Map.of("item", "Required"));
        var body = error(throwsError(exception), 400, "INVALID_SELECTION");
        assertEquals("Choose an item", body.get("message").asText());
        assertEquals("Required", body.at("/data/fields/item").asText());
    }

    @Test
    void fallsBackForAnUnknownCodeWithoutAnExplicitMessage() throws Exception {
        mvc = mvcWith(new DefaultErrorAdvice());
        var exception = new ApiException(HttpStatus.BAD_REQUEST, "CUSTOM_CODE", null, Map.of());
        var body = error(throwsError(exception), 400, "CUSTOM_CODE");
        assertEquals(HttpErrorCode.REQUEST_FAILED.getMessage(), body.get("message").asText());
    }

    @Test
    void expiredSessionPreservesSetCookie() throws Exception {
        var cookie = ResponseCookie.from("refresh", "").httpOnly(true).path("/").maxAge(0).build();
        var response =
                mvc.perform(throwsError(new ExpiredSessionException(cookie)))
                        .andReturn()
                        .getResponse();
        assertExpiredCookie(response);
        assertTrue(response.getCookie("refresh").isHttpOnly());
        assertError(401, "SESSION_EXPIRED", response);
    }

    @Test
    void errorControllerUsesForwardedStatusAndOriginalLocalePath() throws Exception {
        var body =
                error(
                        get("/error")
                                .locale(Locale.forLanguageTag("km"))
                                .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/api/v1/movies")
                                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 503),
                        503,
                        "SERVICE_UNAVAILABLE");
        assertEquals(
                Errors.message(khmerRequest(), "SERVICE_UNAVAILABLE"),
                body.get("message").asText());
        error(get("/error"), 404, "NOT_FOUND");
    }

    @Test
    void errorControllerMapsForwardedExceptionAndUnwrapsServletException() throws Exception {
        error(
                get("/error")
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                        .requestAttr(
                                RequestDispatcher.ERROR_EXCEPTION,
                                new ServletException(new EntityNotFoundException(PRIVATE_DETAIL))),
                404,
                "NOT_FOUND");
        error(
                get("/error")
                        .requestAttr(
                                RequestDispatcher.ERROR_EXCEPTION, new Exception(PRIVATE_DETAIL)),
                500,
                "INTERNAL_ERROR");
    }

    @Test
    void errorControllerPreservesForwardedExceptionHeaders() throws Exception {
        var cookie = ResponseCookie.from("refresh", "").maxAge(0).build();
        var response =
                mvc.perform(
                                get("/error")
                                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                                        .requestAttr(
                                                RequestDispatcher.ERROR_EXCEPTION,
                                                new ExpiredSessionException(cookie)))
                        .andReturn()
                        .getResponse();
        assertExpiredCookie(response);
        assertError(401, "SESSION_EXPIRED", response);
    }

    @ParameterizedTest
    @EnumSource(HttpErrorCode.class)
    void localizesEveryHttpErrorCode(HttpErrorCode code) {
        assertEquals(code.getMessage(), Errors.message(new MockHttpServletRequest(), code.name()));
        String translated = Errors.message(khmerRequest(), code.name());
        assertNotEquals(code.getMessage(), translated);
        if (code != HttpErrorCode.REQUEST_FAILED)
            assertNotEquals(Errors.message(khmerRequest(), "REQUEST_FAILED"), translated);
    }

    private static MockHttpServletRequest khmerRequest() {
        var request = new MockHttpServletRequest("GET", "/api/v1/movies");
        request.addPreferredLocale(Locale.forLanguageTag("km"));
        return request;
    }

    private static void assertExpiredCookie(MockHttpServletResponse response) {
        assertNotNull(response.getHeader(HttpHeaders.SET_COOKIE));
        var cookie = response.getCookie("refresh");
        assertNotNull(cookie);
        assertEquals("", cookie.getValue());
        assertEquals(0, cookie.getMaxAge());
    }

    private MockMvc mvcWith(ApiErrorHandler advice) {
        return MockMvcBuilders.standaloneSetup(new TestEndpoints(), new ApiErrorController(advice))
                .setControllerAdvice(advice)
                .setMessageConverters(new MappingJackson2HttpMessageConverter(json))
                .build();
    }

    private static RequestBuilder jsonRequest(String body) {
        return post("/json").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestBuilder throwsError(Exception exception) {
        return get("/throw").requestAttr("exception", exception);
    }

    private JsonNode error(RequestBuilder request, int status, String code) throws Exception {
        return assertError(status, code, mvc.perform(request).andReturn().getResponse());
    }

    private JsonNode assertError(int status, String code, MockHttpServletResponse response)
            throws Exception {
        assertEquals(status, response.getStatus());
        assertEquals("no-store", response.getHeader(HttpHeaders.CACHE_CONTROL));
        assertEquals(MediaType.APPLICATION_JSON_VALUE, response.getContentType());
        assertFalse(response.getContentAsString().contains(PRIVATE_DETAIL));
        var body = json.readTree(response.getContentAsByteArray());
        assertFalse(body.get("success").asBoolean());
        assertEquals(code, body.at("/data/errorCode").asText());
        return body;
    }

    record Item(@NotBlank String name, int count) {}

    record Payload(List<@Valid Item> items) {}

    @RestControllerAdvice
    static class DefaultErrorAdvice extends ApiErrorHandler {}

    @RestController
    static class TestEndpoints {
        @PostMapping("/json")
        void json(@Valid @RequestBody Payload payload) {}

        @GetMapping("/param")
        void param(@RequestParam("param") String value) {}

        @GetMapping("/header")
        void header(@RequestHeader("header") String value) {}

        @GetMapping("/cookie")
        void cookie(@CookieValue("cookie") String value) {}

        @GetMapping("/throw")
        void fail(@RequestAttribute("exception") Exception exception) throws Exception {
            throw exception;
        }
    }
}
