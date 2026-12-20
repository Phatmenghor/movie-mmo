package com.movie;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.shared.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class Errors {
    public record ErrorDetails(String errorCode) {}

    public static String message(HttpServletRequest request, String code) {
        boolean km = request.getLocale().getLanguage().equals("km");
        return switch (code) {
            case "INVALID_CREDENTIALS" -> km ? "អ៊ីមែល ឬពាក្យសម្ងាត់មិនត្រឹមត្រូវ" : "Invalid credentials";
            case "SESSION_EXPIRED" -> km ? "សម័យចូលប្រើបានផុតកំណត់។ សូមចូលម្ដងទៀត។" : "Session expired. Please sign in again.";
            case "ACCESS_DENIED" -> km ? "អ្នកមិនមានសិទ្ធិចូលប្រើទេ" : "Access denied";
            case "MOVIE_NOT_FOUND" -> km ? "រកមិនឃើញភាពយន្ត" : "Movie not found";
            case "NOT_FOUND" -> km ? "រកមិនឃើញទិន្នន័យ" : "Record not found";
            case "INVALID_VIDEO_SOURCE" -> km ? "ប្រភពវីដេអូមិនត្រឹមត្រូវ" : "Invalid video source";
            case "UPLOAD_TOO_LARGE" -> km ? "ឯកសារលើសទំហំអតិបរមា" : "The file is too large";
            case "IMAGE_UPLOAD_FAILED" -> km ? "មិនអាចផ្ទុករូបភាពឡើងបាន" : "Image upload failed";
            case "VALIDATION_FAILED" -> km ? "សូមពិនិត្យទិន្នន័យដែលអ្នកបានបញ្ចូល" : "Check the information you entered";
            case "CONFLICT" -> km ? "ទិន្នន័យនេះស្ទួន ឬមានទំនាក់ទំនងមិនត្រឹមត្រូវ" : "The record conflicts with existing data";
            case "RATE_LIMITED" -> km ? "សូមរង់ចាំបន្តិច រួចព្យាយាមម្ដងទៀត" : "Try again in a minute";
            case "SIGNED_IN" -> km ? "បានចូលប្រើដោយជោគជ័យ" : "Signed in";
            case "SIGNED_OUT" -> km ? "បានចាកចេញ" : "Signed out";
            case "SESSION_REFRESHED" -> km ? "បានបន្តសម័យចូលប្រើ" : "Session refreshed";
            default -> km ? "មិនអាចបំពេញសំណើបាន" : "Request failed";
        };
    }

    public static ApiResponse<ErrorDetails> body(HttpServletRequest request, String code) {
        return ApiResponse.failure(message(request, code), new ErrorDetails(code));
    }

    public static void write(ObjectMapper mapper, HttpServletRequest request, HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setHeader("Cache-Control", "no-store");
        response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), body(request, code));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> requestError(HttpServletRequest request, ResponseStatusException exception) {
        String path = request.getServletPath();
        String code = switch (exception.getStatusCode().value()) {
            case 400 -> path.contains("/sources") ? "INVALID_VIDEO_SOURCE" : "VALIDATION_FAILED";
            case 401 -> "SESSION_EXPIRED";
            case 403 -> "ACCESS_DENIED";
            case 404 -> path.contains("/movies/") ? "MOVIE_NOT_FOUND" : "NOT_FOUND";
            case 409 -> "CONFLICT";
            case 429 -> "RATE_LIMITED";
            default -> "REQUEST_FAILED";
        };
        String explanation = request.getLocale().getLanguage().equals("km") || exception.getReason() == null
                || exception.getStatusCode().is5xxServerError() ? message(request, code) : exception.getReason();
        return ResponseEntity.status(exception.getStatusCode())
                .body(ApiResponse.failure(explanation, new ErrorDetails(code)));
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> uploadTooLarge(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(body(request, "UPLOAD_TOO_LARGE"));
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> notFound(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body(request, "NOT_FOUND"));
    }

    @ExceptionHandler({org.springframework.web.HttpRequestMethodNotSupportedException.class,
            org.springframework.web.HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ApiResponse<ErrorDetails>> unsupportedRequest(HttpServletRequest request, Exception error) {
        return ResponseEntity.status(((org.springframework.web.ErrorResponse) error).getStatusCode()).body(body(request, "REQUEST_FAILED"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<ErrorDetails>> conflict(HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body(request, "CONFLICT"));
    }

    @ExceptionHandler({org.springframework.http.converter.HttpMessageNotReadableException.class,
            org.springframework.web.bind.MethodArgumentNotValidException.class,
            org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
            org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    ResponseEntity<ApiResponse<ErrorDetails>> unreadable(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(body(request, "VALIDATION_FAILED"));
    }
}
