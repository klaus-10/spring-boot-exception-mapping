package io.github.klaus10.web;

/**
 * The thing the caller asked for does not exist.
 *
 * <p>Worth its own type because the usual stand-in is {@link IllegalArgumentException},
 * which also carries "what you sent is malformed". Those are 404 and 400 - different
 * answers - and collapsing them leaves a client unable to tell a missing record from a
 * bad request.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
