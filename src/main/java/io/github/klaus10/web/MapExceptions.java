package io.github.klaus10.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Routes exceptions thrown by this class or method through an {@link
 * AbstractExceptionMapper}.
 *
 * <p>With no {@link #mapper()}, the aspect looks for a mapper whose {@link
 * AbstractExceptionMapper#handles()} matches the leading capitalised word of the
 * annotated class's name: {@code OrderQueryService} finds {@code OrderExceptionMapper}.
 * Name one explicitly when that guess is wrong - it is a plain string, so a rename that
 * breaks it is caught by {@code ExceptionMappingAspectTest}, not at runtime in
 * production.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@Inherited
public @interface MapExceptions {

    /** Simple class name of the mapper to use, e.g. {@code "OrderExceptionMapper"}. */
    String mapper() default "";
}
