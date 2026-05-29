package com.keyloop.leads.shared.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class LocalDevAuthTokenParser {

    private static final String PREFIX = "user:";

    public Optional<LocalDevAuthToken> parse(String bearerValue) {
        if (bearerValue == null || !bearerValue.startsWith(PREFIX)) {
            return Optional.empty();
        }
        String rawId = bearerValue.substring(PREFIX.length());
        try {
            return Optional.of(new LocalDevAuthToken(UUID.fromString(rawId)));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
