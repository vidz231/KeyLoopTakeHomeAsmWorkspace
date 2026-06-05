package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultLeadNotificationStreamServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock OnlineLeadNotificationPort onlineLeadNotificationPort;

    @Test
    void shouldSubscribeNotificationStreamWhenUserIsAuthenticated() {
        UUID userId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        OnlineLeadNotificationPort.OnlineLeadNotificationSubscription subscription = mock(
            OnlineLeadNotificationPort.OnlineLeadNotificationSubscription.class
        );
        when(user.getId()).thenReturn(userId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(onlineLeadNotificationPort.subscribe(eq(userId), any())).thenReturn(subscription);

        LeadNotificationStreamService.LeadNotificationStreamSubscription result =
            service().subscribe(authentication(userId), notification -> {});

        assertThat(result.userId()).isEqualTo(userId);
        assertThat(result.subscription()).isSameAs(subscription);
        verify(onlineLeadNotificationPort).subscribe(eq(userId), any());
    }

    @Test
    void shouldRejectNotificationStreamWhenAuthenticationIsMissing() {
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(null, "local");
        when(authenticatedUserService.currentUser(authentication))
            .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));

        assertThatThrownBy(() -> service().subscribe(authentication, notification -> {}))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(onlineLeadNotificationPort);
    }

    private DefaultLeadNotificationStreamService service() {
        return new DefaultLeadNotificationStreamService(authenticatedUserService, onlineLeadNotificationPort);
    }

    private UsernamePasswordAuthenticationToken authentication(UUID userId) {
        return new UsernamePasswordAuthenticationToken(userId.toString(), "local");
    }
}
