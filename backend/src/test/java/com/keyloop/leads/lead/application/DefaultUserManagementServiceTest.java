package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.UserManagementContracts.CreateStaffUserCommand;
import com.keyloop.leads.lead.application.contract.UserManagementContracts.StaffUserResponse;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class DefaultUserManagementServiceTest {

    private final AuthenticatedUserService authenticatedUserService = mock(AuthenticatedUserService.class);
    private final AppUserPort appUserPort = mock(AppUserPort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final DefaultUserManagementService service = new DefaultUserManagementService(
        authenticatedUserService,
        appUserPort,
        passwordEncoder
    );
    private final Authentication authentication = mock(Authentication.class);

    @Test
    void shouldCreateSalesUserWhenAdminRequestsValidStaffAccount() {
        AppUser admin = user(UserRole.ADMIN, "Andy Admin", "andy.admin@example.com");
        when(authenticatedUserService.currentUser(authentication)).thenReturn(admin);
        when(appUserPort.existsByEmail("new.sales@example.com")).thenReturn(false);
        when(passwordEncoder.encode("KeyloopDemo!2026")).thenReturn("encoded-password");
        when(appUserPort.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StaffUserResponse response = service.createStaffUser(authentication, new CreateStaffUserCommand(
            "New.Sales@Example.com",
            "New Sales",
            UserRole.SALES,
            "KeyloopDemo!2026",
            "KeyloopDemo!2026"
        ));

        assertThat(response.email()).isEqualTo("new.sales@example.com");
        assertThat(response.displayName()).isEqualTo("New Sales");
        assertThat(response.role()).isEqualTo(UserRole.SALES);
    }

    @Test
    void shouldRejectStaffCreationWhenRoleIsNotAllowed() {
        AppUser admin = user(UserRole.ADMIN, "Andy Admin", "andy.admin@example.com");
        when(authenticatedUserService.currentUser(authentication)).thenReturn(admin);

        assertThatThrownBy(() -> service.createStaffUser(authentication, new CreateStaffUserCommand(
            "new.admin@example.com",
            "New Admin",
            UserRole.ADMIN,
            "KeyloopDemo!2026",
            "KeyloopDemo!2026"
        )))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Role must be SALES or MANAGER");
        verify(appUserPort, never()).save(any());
    }

    @Test
    void shouldRejectStaffCreationWhenEmailAlreadyExists() {
        AppUser admin = user(UserRole.ADMIN, "Andy Admin", "andy.admin@example.com");
        when(authenticatedUserService.currentUser(authentication)).thenReturn(admin);
        when(appUserPort.existsByEmail("alice.sales@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createStaffUser(authentication, new CreateStaffUserCommand(
            "Alice.Sales@Example.com",
            "Alice Duplicate",
            UserRole.SALES,
            "KeyloopDemo!2026",
            "KeyloopDemo!2026"
        )))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Email already exists");
        verify(appUserPort, never()).save(any());
    }

    @Test
    void shouldRejectStaffCreationWhenRequesterIsNotAdmin() {
        AppUser salesperson = user(UserRole.SALES, "Alice Sales", "alice.sales@example.com");
        when(authenticatedUserService.currentUser(authentication)).thenReturn(salesperson);

        assertThatThrownBy(() -> service.createStaffUser(authentication, new CreateStaffUserCommand(
            "new.sales@example.com",
            "New Sales",
            UserRole.SALES,
            "KeyloopDemo!2026",
            "KeyloopDemo!2026"
        )))
            .isInstanceOf(AccessDeniedException.class);
    }

    private AppUser user(UserRole role, String displayName, String email) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(UUID.fromString("10000000-0000-0000-0000-000000000001"));
        lenient().when(dealership.getCode()).thenReturn("NORTH");
        lenient().when(dealership.getName()).thenReturn("North City Motors");
        lenient().when(dealership.getTimezone()).thenReturn("Europe/London");

        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(UUID.randomUUID());
        lenient().when(user.getDisplayName()).thenReturn(displayName);
        lenient().when(user.getEmail()).thenReturn(email);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }
}
