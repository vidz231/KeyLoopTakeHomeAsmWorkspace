package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.application.port.AppUserPort;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultAuthenticatedUserService implements AuthenticatedUserService {

    private final AppUserPort appUserPort;

    public DefaultAuthenticatedUserService(AppUserPort appUserPort) {
        this.appUserPort = appUserPort;
    }

    @Override
    public AppUser currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        UUID userId;
        try {
            userId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return appUserPort.findActiveById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
    }
}
