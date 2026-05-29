package com.keyloop.leads.shared.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogRedactorTest {

    @Test
    void shouldRedactSensitiveQueryValuesWhenRequestLogged() {
        String sanitized = LogRedactor.sanitizeQuery("email=sam@example.com&token=abc123&q=golf");

        assertThat(sanitized).isEqualTo("email=[REDACTED]&token=[REDACTED]&q=golf");
    }
}
