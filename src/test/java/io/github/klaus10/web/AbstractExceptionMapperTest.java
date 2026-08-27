package io.github.klaus10.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("exception mapper resolution")
class AbstractExceptionMapperTest {

    static class BaseFailure extends RuntimeException {
        BaseFailure(String m) { super(m); }
    }

    static class SpecificFailure extends BaseFailure {
        SpecificFailure(String m) { super(m); }
    }

    static class BillingExceptionMapper extends AbstractExceptionMapper {
        @Override
        protected void setupExceptionMapping() {
            map(BaseFailure.class, ErrorStatus.CONFLICT);
            map(ResourceNotFoundException.class, ErrorStatus.FORBIDDEN);
        }
    }

    private final AbstractExceptionMapper mapper = new BillingExceptionMapper();

    @Test
    @DisplayName("a subclass resolves to its superclass's mapping")
    void walksTheHierarchy() {
        // Matching the exact type only would send every subclass to 500, which is the
        // failure mode people hit after introducing a more specific exception.
        assertThat(mapper.toApiException(new SpecificFailure("nope")).status())
                .isEqualTo(ErrorStatus.CONFLICT);
    }

    @Test
    @DisplayName("a declared mapping overrides the shared default")
    void featureMappingWins() {
        assertThat(mapper.toApiException(new ResourceNotFoundException("gone")).status())
                .isEqualTo(ErrorStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("a 4xx keeps the exception's message")
    void clientErrorsKeepTheirMessage() {
        assertThat(mapper.toApiException(new SpecificFailure("already invoiced")))
                .hasMessage("already invoiced");
    }

    @Test
    @DisplayName("a 500 replaces the message")
    void serverFaultsDoNotEchoDetail() {
        assertThat(mapper.toApiException(new RuntimeException("null in column tenant_id")))
                .hasMessage("Internal server error")
                .hasMessageNotContaining("tenant_id");
    }

    @Test
    @DisplayName("a null message falls back to the status text")
    void toleratesANullMessage() {
        assertThat(mapper.toApiException(new SpecificFailure(null)))
                .hasMessage("Conflict");
    }

    @Test
    @DisplayName("statuses know whether they are the server's fault")
    void classifiesServerFaults() {
        assertThat(ErrorStatus.INTERNAL_SERVER_ERROR.isServerFault()).isTrue();
        assertThat(ErrorStatus.SERVICE_UNAVAILABLE.isServerFault()).isTrue();
        assertThat(ErrorStatus.TOO_MANY_REQUESTS.isServerFault()).isFalse();
        assertThat(ErrorStatus.NOT_FOUND.isServerFault()).isFalse();
    }
}
