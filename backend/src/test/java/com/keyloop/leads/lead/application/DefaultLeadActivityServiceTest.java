package com.keyloop.leads.lead.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.UserRole;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class DefaultLeadActivityServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock LeadActivityPort leadActivityPort;
    @Mock LeadResponseMapper mapper;
    @Mock LeadRealtimeService leadRealtimeService;
    @InjectMocks DefaultLeadActivityService service;

    @Test
    void shouldPersistActivityAndTouchLeadWhenValidActivityLogged() {
        UUID leadId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.logActivity(
            new UsernamePasswordAuthenticationToken(UUID.randomUUID().toString(), "local"),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.CALL,
                "Called customer",
                "Customer asked about availability.",
                Instant.parse("2026-05-29T09:00:00Z"),
                null
            )
        );

        verify(leadActivityPort).save(any(LeadActivity.class));
        verify(lead).touchLead();
        verify(leadPort).save(lead);
        verify(leadRealtimeService).publishActivityLogged(lead);
    }
}
