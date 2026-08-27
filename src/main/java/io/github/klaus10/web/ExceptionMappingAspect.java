package io.github.klaus10.web;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns an exception thrown inside a {@link MapExceptions} class into an {@link
 * ApiException} carrying the status its feature's mapper chose.
 *
 * <p>Register it as a bean and enable AspectJ auto-proxying:
 *
 * <pre>{@code
 * @Configuration
 * @EnableAspectJAutoProxy
 * class ExceptionMappingConfig {
 *     @Bean
 *     ExceptionMappingAspect exceptionMappingAspect(List<AbstractExceptionMapper> mappers) {
 *         return new ExceptionMappingAspect(mappers);
 *     }
 * }
 * }</pre>
 */
@Aspect
public class ExceptionMappingAspect {

    private static final Logger log = LoggerFactory.getLogger(ExceptionMappingAspect.class);

    private final Map<String, AbstractExceptionMapper> byClassName = new HashMap<>();
    private final Map<String, AbstractExceptionMapper> byHandledPrefix = new HashMap<>();

    public ExceptionMappingAspect(List<AbstractExceptionMapper> mappers) {
        for (AbstractExceptionMapper mapper : mappers) {
            byClassName.put(mapper.getClass().getSimpleName(), mapper);
            byHandledPrefix.put(mapper.handles(), mapper);
        }
        log.info("Exception mappers registered: {}", byClassName.keySet());
    }

    @Around("@within(io.github.klaus10.web.MapExceptions) "
            + "|| @annotation(io.github.klaus10.web.MapExceptions)")
    public Object mapExceptions(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            return joinPoint.proceed();
        } catch (ApiException alreadyClassified) {
            // Something below has already decided. Re-mapping would relabel it by the
            // outer class's mapper, which is how a deliberate 403 becomes a 500.
            throw alreadyClassified;
        } catch (RuntimeException e) {
            Class<?> targetClass = joinPoint.getTarget().getClass();
            AbstractExceptionMapper mapper = mapperFor(targetClass, joinPoint);

            if (mapper != null) {
                // The mapper logs, at the level the resolved status implies. Logging here
                // as well would double every line, and this frame does not yet know
                // whether it is holding a server fault or a rejected request.
                throw mapper.toApiException(e);
            }

            if (isAnsweredAsClientError(e)) {
                // Spring's own handling answers these 4xx, so they are the caller's
                // mistake. A stack trace for each is noise that hides real faults.
                log.warn("Rejected from {}: {}: {}", targetClass.getSimpleName(),
                        e.getClass().getSimpleName(), e.getMessage());
            } else {
                log.error("No mapper for {} thrown by {}", e.getClass().getSimpleName(),
                        targetClass.getSimpleName(), e);
            }
            throw e;
        } catch (Exception e) {
            throw new ApiException(ErrorStatus.INTERNAL_SERVER_ERROR, e);
        }
    }

    private AbstractExceptionMapper mapperFor(Class<?> targetClass, ProceedingJoinPoint joinPoint) {
        MapExceptions annotation = targetClass.getAnnotation(MapExceptions.class);
        if (annotation == null) {
            Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
            annotation = method.getAnnotation(MapExceptions.class);
        }

        if (annotation != null && !annotation.mapper().isEmpty()) {
            AbstractExceptionMapper named = byClassName.get(annotation.mapper());
            if (named == null) {
                // Worth a line at WARN: a typo here silently degrades every response from
                // this class to an unmapped 500, and nothing else would say so.
                log.warn("{} names mapper '{}', which is not registered. Known: {}",
                        targetClass.getSimpleName(), annotation.mapper(), byClassName.keySet());
            }
            return named;
        }

        return byHandledPrefix.get(leadingWordOf(targetClass.getSimpleName()));
    }

    /**
     * The leading capitalised word of a class name: {@code OrderQueryService} to
     * {@code Order}.
     */
    static String leadingWordOf(String className) {
        for (int i = 1; i < className.length(); i++) {
            if (Character.isUpperCase(className.charAt(i))) {
                return className.substring(0, i);
            }
        }
        return className;
    }

    /**
     * Whether Spring MVC's default handling already answers this with a 4xx.
     *
     * <p>Kept deliberately narrow - only the types {@code ResponseEntityExceptionHandler}
     * and the common {@code @ControllerAdvice} treat as client errors. Everything else
     * still gets a trace.
     */
    private boolean isAnsweredAsClientError(RuntimeException e) {
        return e instanceof IllegalArgumentException
                || e instanceof IllegalStateException
                || e instanceof ResourceNotFoundException;
    }
}
