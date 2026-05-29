package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.AuthContracts.LoginCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.DealershipResponse;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.server.ResponseStatusException;

class DefaultAuthServiceTest {

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final ReferenceDataService referenceDataService = mock(ReferenceDataService.class);
    private final DefaultAuthService service = new DefaultAuthService(authenticationManager, referenceDataService);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAuthenticateStaffUserWhenCredentialsAreValid() {
        UUID userId = UUID.fromString("20000000-0000-0000-0000-000000000003");
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            userId.toString(),
            "password",
            java.util.List.of()
        );
        CurrentUserResponse currentUser = new CurrentUserResponse(
            userId,
            "Mia Manager",
            "mia.manager@example.com",
            UserRole.MANAGER,
            new DealershipResponse(
                UUID.fromString("10000000-0000-0000-0000-000000000001"),
                "NORTH",
                "North City Motors",
                "Europe/London"
            )
        );
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(referenceDataService.currentUser(authentication)).thenReturn(currentUser);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        CurrentUserResponse result = service.login(
            new LoginCommand("mia.manager@example.com", "KeyloopDemo!2026"),
            request,
            response
        );

        assertThat(result).isEqualTo(currentUser);
        assertThat(request.getSession(false)
            .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)).isNotNull();
    }

    @Test
    void shouldRejectLoginWhenPasswordIsInvalid() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.login(
            new LoginCommand("mia.manager@example.com", "wrong-password"),
            new MockHttpServletRequest(),
            new MockHttpServletResponse()
        ))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Invalid email or password");
    }
}
