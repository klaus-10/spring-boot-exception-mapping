package io.github.klaus10.web;

/**
 * The HTTP status an exception resolves to, with a default message for the cases where
 * the exception has nothing safe to say.
 *
 * <p>Only statuses with a general meaning are listed. Application-specific outcomes -
 * "consent required", "export allowed once per day" - belong in your own enum or in the
 * message of the exception, not here; a shared library that accumulates them stops being
 * shared.
 */
public enum ErrorStatus {

    BAD_REQUEST(400, "Bad request"),
    UNAUTHORIZED(401, "Unauthorized"),
    PAYMENT_REQUIRED(402, "Payment required"),
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Resource not found"),
    METHOD_NOT_ALLOWED(405, "Method not allowed"),
    CONFLICT(409, "Conflict"),
    UNPROCESSABLE_ENTITY(422, "Validation error"),
    TOO_MANY_REQUESTS(429, "Too many requests"),
    INTERNAL_SERVER_ERROR(500, "Internal server error"),
    SERVICE_UNAVAILABLE(503, "Service unavailable");

    private final int httpStatus;
    private final String message;

    ErrorStatus(int httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String message() {
        return message;
    }

    public boolean isServerFault() {
        return httpStatus >= 500;
    }
}
