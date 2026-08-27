package io.github.klaus10.web;

/**
 * An exception that already knows what HTTP status it means.
 *
 * <p>Produced by an {@link AbstractExceptionMapper} at the boundary, so that everything
 * inside a feature can throw its own domain exceptions and only one place decides how
 * they are answered.
 */
public class ApiException extends RuntimeException {

    private final ErrorStatus status;

    public ApiException(ErrorStatus status) {
        super(status.message());
        this.status = status;
    }

    public ApiException(ErrorStatus status, String message) {
        super(message);
        this.status = status;
    }

    public ApiException(ErrorStatus status, Throwable cause) {
        super(status.message(), cause);
        this.status = status;
    }

    public ApiException(ErrorStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public ErrorStatus status() {
        return status;
    }
}
