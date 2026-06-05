package com.keyloop.leads.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.keyloop.leads.shared.logging.TraceIdConstants;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

class SecurityConfigTest {

    @Test
    void shouldAllowDatadogTraceHeadersWhenCorsConfigurationIsBuilt() {
        SecurityConfig securityConfig = new SecurityConfig();
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/v1/leads");

        CorsConfiguration configuration = securityConfig
            .corsConfigurationSource(new MockEnvironment())
            .getCorsConfiguration(request);

        assertThat(configuration).isNotNull();
        assertThat(configuration.getAllowedHeaders())
            .containsAll(List.of(
                TraceIdConstants.TRACE_ID_HEADER,
                "X-CSRF-TOKEN",
                "x-datadog-origin",
                "x-datadog-trace-id",
                "x-datadog-parent-id",
                "x-datadog-sampling-priority",
                "traceparent",
                "tracestate",
                "baggage"
            ));
    }
}
