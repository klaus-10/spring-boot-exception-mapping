package io.github.klaus10.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * One feature's decision about which of its exceptions means which HTTP status.
 *
 * <p>Extend it once per feature, register the mapper as a bean, and annotate the class
 * whose exceptions it should classify with {@link MapExceptions}.
 *
 * <pre>{@code
 * @Component
 * class OrderExceptionMapper extends AbstractExceptionMapper {
 *     @Override
 *     protected void setupExceptionMapping() {
 *         map(OrderNotPayableException.class, ErrorStatus.PAYMENT_REQUIRED);
 *         map(DuplicateOrderException.class, ErrorStatus.CONFLICT);
 *     }
 * }
 * }</pre>
 */
public abstract class AbstractExceptionMapper {

    private static final Logger log = LoggerFactory.getLogger(AbstractExceptionMapper.class);

    /**
     * What every feature gets without declaring it.
     *
     * <p>Without these, an exception a feature had not listed became a 500 with its
     * message replaced - so a service throwing {@code IllegalArgumentException("no such
     * order")} answered 500 and said nothing, while the identical exception thrown
     * outside a mapped class was already answered 400 by the {@code @ControllerAdvice}.
     * Two paths, two answers, one exception. A feature's own mapping still wins.
     */
    private static final Map<Class<?>, ErrorStatus> DEFAULTS = Map.of(
            ResourceNotFoundException.class, ErrorStatus.NOT_FOUND,
            IllegalArgumentException.class, ErrorStatus.BAD_REQUEST);

    private final Map<Class<?>, ErrorStatus> mappings = new HashMap<>();

    protected AbstractExceptionMapper() {
        setupExceptionMapping();
    }

    /** Declare this feature's mappings here by calling {@link #map}. */
    protected abstract void setupExceptionMapping();

    protected final void map(Class<? extends RuntimeException> type, ErrorStatus status) {
        mappings.put(type, status);
    }

    /**
     * The name this mapper answers to when {@link MapExceptions} does not name one
     * explicitly.
     *
     * <p>Defaults to the class's simple name with a trailing {@code ExceptionMapper}
     * removed, so {@code OrderExceptionMapper} serves classes whose names begin
     * {@code Order}. Override it when the convention does not fit rather than renaming
     * the class to satisfy it.
     */
    public String handles() {
        String name = getClass().getSimpleName();
        return name.endsWith("ExceptionMapper")
                ? name.substring(0, name.length() - "ExceptionMapper".length())
                : name;
    }

    public ApiException toApiException(RuntimeException e) {
        ErrorStatus status = resolve(e.getClass());
        logAt(status, e);

        // A 500 must not echo the exception's message: it is written for a developer and
        // routinely names a table, a column or a constraint.
        String message = status == ErrorStatus.INTERNAL_SERVER_ERROR || e.getMessage() == null
                ? status.message()
                : e.getMessage();

        return new ApiException(status, message);
    }

    /**
     * Walks the exception's superclasses rather than matching its exact type, so a
     * subclass of something the feature has classified is classified the same way instead
     * of falling through to 500.
     */
    private ErrorStatus resolve(Class<?> exceptionType) {
        for (Class<?> type = exceptionType; type != null && type != Object.class; type = type.getSuperclass()) {
            ErrorStatus declared = mappings.get(type);
            if (declared != null) {
                return declared;
            }
            ErrorStatus fallback = DEFAULTS.get(type);
            if (fallback != null) {
                return fallback;
            }
        }
        return ErrorStatus.INTERNAL_SERVER_ERROR;
    }

    /**
     * A fault the server is responsible for is worth a stack trace; a rule the caller
     * broke is not.
     *
     * <p>Logging every mapped exception at ERROR with a trace makes a mistyped password
     * and a null pointer look identical - around a hundred lines each. That buries real
     * faults, inflates the log bill, and makes any "5xx rate" alert unusable, because its
     * threshold is zero and a wrong password is not a 5xx.
     */
    private void logAt(ErrorStatus status, RuntimeException e) {
        if (status.isServerFault()) {
            log.error("Unhandled fault mapped to {}", status.httpStatus(), e);
        } else {
            log.warn("Rejected with {}: {}: {}", status.httpStatus(),
                    e.getClass().getSimpleName(), e.getMessage());
        }
    }
}
