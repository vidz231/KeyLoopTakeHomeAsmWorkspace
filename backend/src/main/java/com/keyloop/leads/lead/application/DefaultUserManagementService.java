package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.UserManagementContracts.CreateStaffUserCommand;
import com.keyloop.leads.lead.application.contract.UserManagementContracts.StaffUserResponse;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultUserManagementService implements UserManagementService {

    private static final Set<UserRole> CREATEABLE_ROLES = Set.of(UserRole.SALES, UserRole.MANAGER);

    private final AuthenticatedUserService authenticatedUserService;
    private final AppUserPort appUserPort;
    private final PasswordEncoder passwordEncoder;

    public DefaultUserManagementService(
        AuthenticatedUserService authenticatedUserService,
        AppUserPort appUserPort,
        PasswordEncoder passwordEncoder
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.appUserPort = appUserPort;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public StaffUserResponse createStaffUser(Authentication authentication, CreateStaffUserCommand command) {
        AppUser admin = authenticatedUserService.currentUser(authentication);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException("Only admins can create staff users");
        }
        if (!CREATEABLE_ROLES.contains(command.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be SALES or MANAGER");
        }
        if (!command.password().equals(command.passwordConfirmation())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password confirmation does not match");
        }

        String normalizedEmail = normalizeEmail(command.email());
        if (appUserPort.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }

        AppUser user = AppUser.create(
            UUID.randomUUID(),
            admin.getDealership(),
            normalizedEmail,
            command.displayName().trim(),
            command.role(),
            passwordEncoder.encode(command.password())
        );

        return response(appUserPort.save(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private StaffUserResponse response(AppUser user) {
        return new StaffUserResponse(user.getId(), user.getDisplayName(), user.getEmail(), user.getRole());
    }
}
