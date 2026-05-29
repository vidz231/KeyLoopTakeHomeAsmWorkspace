package com.keyloop.leads.shared.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogRedactorTest {

    @Test
    void shouldRedactSensitiveQueryValuesWhenRequestLogged() {
        String sanitized = LogRedactor.sanitizeQuery("email=sam@example.com&token=abc123&q=golf");

        assertThat(sanitized).isEqualTo("email=[REDACTED]&token=[REDACTED]&q=golf");
    }

    @Test
    void shouldRedactBearerTokenEmailPhoneAndNotesWhenRequestLogged() {
        String sanitized = LogRedactor.sanitizeQuery(
            "authorization=Bearer user:20000000-0000-0000-0000-000000000001"
                + "&email=sam.taylor@example.com"
                + "&phone=%2B441111111111"
                + "&notes=Customer asked about availability"
                + "&q=golf"
        );

        assertThat(sanitized).isEqualTo(
            "authorization=[REDACTED]&email=[REDACTED]&phone=[REDACTED]&notes=[REDACTED]&q=golf"
        );
    }
}
