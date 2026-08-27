package io.github.klaus10.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/**
 * Renders an {@link ApiException} as an HTTP response.
 *
 * <p>Import it, or copy it and shape the body to whatever your clients already expect -
 * the body format is the part every project disagrees about, and the mapping above it is
 * the part worth sharing.
 *
 * <p>Deliberately not a {@code ProblemDetail} (RFC 9457) response. If that is what you
 * want, Zalando's {@code problem-spring-web} does it thoroughly and this module has
 * nothing to add.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException e) {
        return body(e.status().httpStatus(), e.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException e) {
        return body(HttpStatus.NOT_FOUND.value(), e.getMessage());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, Object>> handleBadRequest(RuntimeException e) {
        return body(HttpStatus.BAD_REQUEST.value(), e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleAnythingElse(Exception e) {
        // The exception's own message is not echoed. Anything that reaches here was not
        // written for a client to read and routinely names a table, a column, a file path
        // or a host.
        return body(HttpStatus.INTERNAL_SERVER_ERROR.value(),
                ErrorStatus.INTERNAL_SERVER_ERROR.message());
    }

    private ResponseEntity<Map<String, Object>> body(int status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status,
                "message", message == null ? "" : message,
                "timestamp", Instant.now().toString()));
    }
}
