# spring-boot-exception-mapping

Each feature declares what its own exceptions mean; one aspect applies that at the
boundary. The log level follows the resolved HTTP status.

Java 21 · Spring Framework 6.2 · Apache-2.0

## Should you use this?

Probably check [`problem-spring-web`](https://github.com/zalando/problem-spring-web)
first. Zalando's library covers exception-to-response mapping thoroughly and produces RFC
9457 `ProblemDetail` bodies, which is what most teams want.

This one is smaller and exists for two behaviours it does differently. If neither is a
problem you have, use theirs.

## The two behaviours

**1. The log level follows the status.**

A rejected request is one line at WARN. Only a server fault gets a stack trace.

Logging every mapped exception at ERROR with a trace makes a mistyped password and a null
pointer look identical — roughly a hundred lines each. That buries real faults, inflates
the log bill, and makes any "5xx rate" alert unusable: its threshold is zero, and a wrong
password is not a 5xx.

**2. A 500 never echoes the exception's message.**

Anything reaching that path was written for a developer and routinely names a table, a
column, a file path or a host. Client errors keep their message, because that message is
the answer to the caller's question.

## Usage

```java
@Component
class OrderExceptionMapper extends AbstractExceptionMapper {
    @Override
    protected void setupExceptionMapping() {
        map(OrderNotPayableException.class, ErrorStatus.PAYMENT_REQUIRED);
        map(DuplicateOrderException.class, ErrorStatus.CONFLICT);
    }
}

@MapExceptions
@Service
class OrderQueryService {
    // throws its own exceptions, unaware of HTTP
}
```

```java
@Configuration
@EnableAspectJAutoProxy
class ExceptionMappingConfig {
    @Bean
    ExceptionMappingAspect exceptionMappingAspect(List<AbstractExceptionMapper> mappers) {
        return new ExceptionMappingAspect(mappers);
    }
}
```

Mappers are found by the leading capitalised word of the annotated class's name:
`OrderQueryService` finds `OrderExceptionMapper`. Name one explicitly with
`@MapExceptions(mapper = "...")` when that guess is wrong.

`ApiExceptionHandler` renders the result as JSON. Import it, or copy it and shape the body
to whatever your clients already expect — the body format is the part every project
disagrees about; the mapping above it is the part worth sharing.

## Shared defaults

`IllegalArgumentException` maps to 400 and `ResourceNotFoundException` to 404 without each
feature restating it. Without that, an exception a feature had not listed became a 500
with its message replaced, while the identical exception thrown outside a mapped class was
already answered 400 by the `@ControllerAdvice` — two paths, two answers, one exception. A
feature's own mapping still wins.

Resolution walks the exception's superclasses, so a subclass of something you have
classified is classified the same way rather than falling through to 500.

An `ApiException` thrown further down is never re-mapped. Re-mapping is how a deliberate
403 becomes a 500.

## Installing

Not on Maven Central yet.

```bash
./gradlew publishToMavenLocal
```

```kotlin
dependencies {
    implementation("io.github.klaus10:spring-boot-exception-mapping:0.1.0")
}
```

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md).

## Licence

Apache-2.0. See [LICENSE](LICENSE).
