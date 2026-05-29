package com.keyloop.leads.shared.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class CrmUserDetailsServiceTest {

    private final AppUserPort appUserPort = mock(AppUserPort.class);
    private final CrmUserDetailsService service = new CrmUserDetailsService(appUserPort);

    @Test
    void shouldRejectWebsiteIntegrationLoginWhenCredentialsAreValid() {
        AppUser website = mock(AppUser.class);
        when(website.getRole()).thenReturn(UserRole.WEBSITE_INTEGRATION);
        when(appUserPort.findActiveByEmail("website@example.com")).thenReturn(Optional.of(website));

        assertThatThrownBy(() -> service.loadUserByUsername("website@example.com"))
            .isInstanceOf(UsernameNotFoundException.class);
    }
}
