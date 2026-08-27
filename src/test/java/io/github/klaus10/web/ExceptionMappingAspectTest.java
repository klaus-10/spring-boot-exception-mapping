package io.github.klaus10.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("exception mapping aspect")
class ExceptionMappingAspectTest {

    static class OrderNotPayableException extends RuntimeException {
        OrderNotPayableException(String m) { super(m); }
    }

    static class OrderExceptionMapper extends AbstractExceptionMapper {
        @Override
        protected void setupExceptionMapping() {
            map(OrderNotPayableException.class, ErrorStatus.PAYMENT_REQUIRED);
        }
    }

    interface Orders {
        String ok();
        String notPayable();
        String badArgument();
        String unmapped();
        String alreadyClassified();
    }

    @MapExceptions
    static class OrderQueryService implements Orders {
        public String ok() { return "fine"; }
        public String notPayable() { throw new OrderNotPayableException("card declined"); }
        public String badArgument() { throw new IllegalArgumentException("no such order"); }
        public String unmapped() { throw new UnsupportedOperationException("boom"); }
        public String alreadyClassified() { throw new ApiException(ErrorStatus.FORBIDDEN, "not yours"); }
    }

    private Orders proxy(Object target, AbstractExceptionMapper... mappers) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new ExceptionMappingAspect(List.of(mappers)));
        return factory.getProxy();
    }

    private Orders orders() {
        return proxy(new OrderQueryService(), new OrderExceptionMapper());
    }

    @Test
    @DisplayName("a successful call is untouched")
    void passesThrough() {
        assertThat(orders().ok()).isEqualTo("fine");
    }

    @Test
    @DisplayName("the feature's own mapping decides the status")
    void appliesTheDeclaredMapping() {
        assertThatThrownBy(() -> orders().notPayable())
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status())
                        .isEqualTo(ErrorStatus.PAYMENT_REQUIRED))
                .hasMessage("card declined");
    }

    @Test
    @DisplayName("IllegalArgumentException is a 400 without the feature declaring it")
    void appliesTheSharedDefaults() {
        // The regression this default exists for: it used to become a 500 with the
        // message replaced, while the identical exception thrown outside a mapped class
        // was already answered 400.
        assertThatThrownBy(() -> orders().badArgument())
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(ErrorStatus.BAD_REQUEST))
                .hasMessage("no such order");
    }

    @Test
    @DisplayName("an unmapped exception becomes a 500 that does not echo its message")
    void unmappedIsAServerFaultWithoutLeakingDetail() {
        assertThatThrownBy(() -> orders().unmapped())
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status())
                        .isEqualTo(ErrorStatus.INTERNAL_SERVER_ERROR))
                .hasMessage("Internal server error")
                .hasMessageNotContaining("boom");
    }

    @Test
    @DisplayName("an ApiException thrown below is not re-mapped")
    void doesNotReclassifyADecisionAlreadyMade() {
        // Re-mapping would relabel a deliberate 403 as whatever the outer class's mapper
        // makes of it, which in the common case is a 500.
        assertThatThrownBy(() -> orders().alreadyClassified())
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).status()).isEqualTo(ErrorStatus.FORBIDDEN))
                .hasMessage("not yours");
    }

    @Test
    @DisplayName("with no mapper at all, the original exception is rethrown unchanged")
    void rethrowsWhenNothingIsRegistered() {
        Orders bare = proxy(new OrderQueryService());

        assertThatThrownBy(bare::notPayable)
                .isInstanceOf(OrderNotPayableException.class)
                .hasMessage("card declined");
    }

    @Nested
    @DisplayName("mapper lookup")
    class Lookup {

        @Test
        @DisplayName("finds a mapper by the leading word of the class name")
        void byConvention() {
            assertThat(ExceptionMappingAspect.leadingWordOf("OrderQueryService")).isEqualTo("Order");
            assertThat(ExceptionMappingAspect.leadingWordOf("Order")).isEqualTo("Order");
            assertThat(ExceptionMappingAspect.leadingWordOf("OrderService$$SpringCGLIB")).isEqualTo("Order");
        }

        @Test
        @DisplayName("handles() strips the ExceptionMapper suffix")
        void handledPrefix() {
            assertThat(new OrderExceptionMapper().handles()).isEqualTo("Order");
        }

        @Test
        @DisplayName("an explicitly named mapper wins over the convention")
        void explicitNameWins() {
            @MapExceptions(mapper = "OrderExceptionMapper")
            class ShippingReadModel implements Orders {
                public String ok() { return "fine"; }
                public String notPayable() { throw new OrderNotPayableException("card declined"); }
                public String badArgument() { throw new IllegalArgumentException("x"); }
                public String unmapped() { throw new UnsupportedOperationException("x"); }
                public String alreadyClassified() { throw new ApiException(ErrorStatus.FORBIDDEN); }
            }

            // Nothing named Shipping* is registered, so only the explicit name can find it.
            Orders shipping = proxy(new ShippingReadModel(), new OrderExceptionMapper());

            assertThatThrownBy(shipping::notPayable)
                    .isInstanceOf(ApiException.class)
                    .satisfies(e -> assertThat(((ApiException) e).status())
                            .isEqualTo(ErrorStatus.PAYMENT_REQUIRED));
        }
    }
}
