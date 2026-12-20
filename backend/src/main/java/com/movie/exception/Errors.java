package com.movie.exception;

import com.movie.shared.constant.AuthHttp;
import com.movie.shared.constant.HttpErrorCode;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.ErrorDetails;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class Errors extends ApiErrorHandler {
    @Override
    protected String errorCode(HttpStatusCode status, Exception error, WebRequest request) {
        if (error instanceof ExpiredSessionException) return AuthHttp.SESSION_EXPIRED;
        if (error instanceof ResponseStatusException && !(error instanceof ApiException)) {
            if (request instanceof ServletWebRequest servlet) {
                String path = requestPath(servlet.getRequest());
                if (status.value() == 400 && path.contains("/sources"))
                    return "INVALID_VIDEO_SOURCE";
                if (status.value() == 404 && path.contains("/movies/")) return "MOVIE_NOT_FOUND";
            }
        }
        return super.errorCode(status, error, request);
    }

    @Override
    protected String errorMessage(String code, String reason, WebRequest request) {
        if (!(request instanceof ServletWebRequest web))
            return super.errorMessage(code, reason, request);
        var servlet = web.getRequest();
        if (reason != null && !reason.isBlank() && !useKhmer(servlet)) return reason;
        return message(servlet, code);
    }

    public static String message(HttpServletRequest request, String code) {
        boolean km = useKhmer(request);
        return switch (code) {
            case "INVALID_CREDENTIALS" ->
                    km ? "អ៊ីមែល ឬពាក្យសម្ងាត់មិនត្រឹមត្រូវ" : "Invalid credentials";
            case "SESSION_EXPIRED" ->
                    km
                            ? "សម័យចូលប្រើបានផុតកំណត់។ សូមចូលម្ដងទៀត។"
                            : "Session expired. Please sign in again.";
            case "AUTHENTICATION_REQUIRED" ->
                    km
                            ? "សូមចូលប្រើដើម្បីបន្ត"
                            : HttpErrorCode.AUTHENTICATION_REQUIRED.getMessage();
            case "ACCESS_DENIED" -> km ? "អ្នកមិនមានសិទ្ធិចូលប្រើទេ" : "Access denied";
            case "MOVIE_NOT_FOUND" -> km ? "រកមិនឃើញភាពយន្ត" : "Movie not found";
            case "NOT_FOUND" -> km ? "រកមិនឃើញទិន្នន័យ" : "Record not found";
            case "METHOD_NOT_ALLOWED" ->
                    km
                            ? "វិធីសាស្ត្រស្នើសុំនេះមិនត្រូវបានអនុញ្ញាតទេ"
                            : HttpErrorCode.METHOD_NOT_ALLOWED.getMessage();
            case "INVALID_VIDEO_SOURCE" -> km ? "ប្រភពវីដេអូមិនត្រឹមត្រូវ" : "Invalid video source";
            case "UPLOAD_TOO_LARGE" -> km ? "ឯកសារលើសទំហំអតិបរមា" : "The file is too large";
            case "UNSUPPORTED_MEDIA_TYPE" ->
                    km
                            ? "ប្រភេទមាតិកាដែលបានផ្ញើមិនត្រូវបានគាំទ្រទេ"
                            : HttpErrorCode.UNSUPPORTED_MEDIA_TYPE.getMessage();
            case "IMAGE_UPLOAD_FAILED" -> km ? "មិនអាចផ្ទុករូបភាពឡើងបាន" : "Image upload failed";
            case "VALIDATION_FAILED" ->
                    km ? "សូមពិនិត្យទិន្នន័យដែលអ្នកបានបញ្ចូល" : "Check the information you entered";
            case "CONFLICT" ->
                    km
                            ? "ទិន្នន័យនេះស្ទួន ឬមានទំនាក់ទំនងមិនត្រឹមត្រូវ"
                            : "The record conflicts with existing data";
            case "RATE_LIMITED" ->
                    km ? "សូមរង់ចាំបន្តិច រួចព្យាយាមម្ដងទៀត" : "Try again in a minute";
            case "SERVICE_UNAVAILABLE" ->
                    km
                            ? "សេវាកម្មមិនអាចប្រើបានជាបណ្ដោះអាសន្ន"
                            : HttpErrorCode.SERVICE_UNAVAILABLE.getMessage();
            case "INTERNAL_ERROR" ->
                    km ? "មានបញ្ហាដែលមិនបានរំពឹងទុក" : HttpErrorCode.INTERNAL_ERROR.getMessage();
            case "REQUEST_FAILED" ->
                    km ? "មិនអាចបំពេញសំណើបាន" : HttpErrorCode.REQUEST_FAILED.getMessage();
            case "SIGNED_IN" -> km ? "បានចូលប្រើដោយជោគជ័យ" : "Signed in";
            case "SIGNED_OUT" -> km ? "បានចាកចេញ" : "Signed out";
            case "SESSION_REFRESHED" -> km ? "បានបន្តសម័យចូលប្រើ" : "Session refreshed";
            default -> km ? "មិនអាចបំពេញសំណើបាន" : english(code);
        };
    }

    private static boolean useKhmer(HttpServletRequest request) {
        if (!"km".equals(request.getLocale().getLanguage())) return false;
        String path = requestPath(request);
        return path.equals("/api/v1/movies")
                || path.startsWith("/api/v1/movies/")
                || path.equals("/api/v1/categories")
                || path.equals("/api/v1/movie-types")
                || path.equals("/api/v1/groups")
                || path.equals("/api/v1/playback/events");
    }

    private static String requestPath(HttpServletRequest request) {
        var original = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String uri = original instanceof String path ? path : request.getRequestURI();
        String context = request.getContextPath();
        return uri.startsWith(context) ? uri.substring(context.length()) : uri;
    }

    private static String english(String code) {
        try {
            return HttpErrorCode.valueOf(code).getMessage();
        } catch (IllegalArgumentException unknown) {
            return HttpErrorCode.REQUEST_FAILED.getMessage();
        }
    }

    public static ApiResponse<ErrorDetails> body(HttpServletRequest request, String code) {
        return ApiResponse.failure(message(request, code), new ErrorDetails(code));
    }
}
