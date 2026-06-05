package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadFollowUp;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultLeadActivityServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock LeadActivityPort leadActivityPort;
    @Mock LeadFollowUpPort leadFollowUpPort;
    @Mock LeadResponseMapper mapper;
    @Mock LeadRealtimeService leadRealtimeService;
    @Mock LeadStatusLifecyclePolicy leadStatusLifecyclePolicy;
    @Mock LeadStatusNotificationService leadStatusNotificationService;
    @InjectMocks DefaultLeadActivityService service;

    @Test
    void shouldPersistActivityAndTouchLeadWhenValidActivityLogged() {
        UUID leadId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getStatus()).thenReturn(LeadStatus.CONTACTED);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leadStatusLifecyclePolicy.statusAfterActivity(LeadStatus.CONTACTED, LeadActivityType.CALL))
            .thenReturn(LeadStatus.CONTACTED);

        service.logActivity(
            new UsernamePasswordAuthenticationToken(UUID.randomUUID().toString(), "local"),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.CALL,
                "Called customer",
                "Customer asked about availability.",
                Instant.parse("2026-05-29T09:00:00Z"),
                null,
                null
            )
        );

        verify(leadActivityPort).save(any(LeadActivity.class));
        verify(leadFollowUpPort, never()).save(any());
        verify(lead).touchLead();
        verify(leadPort).save(lead);
        verify(leadRealtimeService).publishActivityLogged(lead);
        verify(leadRealtimeService, never()).publishStatusChanged(any(), any(), any());
        verify(leadStatusNotificationService, never()).notifyStatusChanged(any(), any(), any());
    }

    @Test
    void shouldUpdateLeadStatusWhenContactActivityLoggedForNewLead() {
        UUID leadId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getStatus()).thenReturn(LeadStatus.NEW, LeadStatus.CONTACTED);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leadStatusLifecyclePolicy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.CALL))
            .thenReturn(LeadStatus.CONTACTED);

        service.logActivity(
            new UsernamePasswordAuthenticationToken(UUID.randomUUID().toString(), "local"),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.CALL,
                "Called customer",
                "Customer asked about availability.",
                Instant.parse("2026-05-29T09:00:00Z"),
                null,
                null
            )
        );

        verify(lead).updateStatus(LeadStatus.CONTACTED);
        verify(lead, never()).touchLead();
        verify(leadPort).save(lead);
        verify(leadActivityPort, times(2)).save(any(LeadActivity.class));
        verify(leadStatusNotificationService).notifyStatusChanged(user, lead, LeadStatus.NEW);
        verify(leadRealtimeService).publishStatusChanged(lead, LeadStatus.NEW, LeadStatus.CONTACTED);
        verify(leadRealtimeService).publishActivityLogged(lead);
    }

    @Test
    void shouldCreateOpenFollowUpWhenActivitySchedulesNextFollowUp() {
        UUID leadId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        Instant dueAt = Instant.parse("2026-05-30T09:00:00Z");
        ArgumentCaptor<LeadFollowUp> followUpCaptor = ArgumentCaptor.forClass(LeadFollowUp.class);
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leadFollowUpPort.save(any(LeadFollowUp.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.logActivity(
            authentication(),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.EMAIL,
                "Sent booking link",
                "Customer prefers email.",
                Instant.parse("2026-05-29T09:00:00Z"),
                dueAt,
                null
            )
        );

        verify(leadFollowUpPort).save(followUpCaptor.capture());
        LeadFollowUp followUp = followUpCaptor.getValue();
        assertThat(followUp.getLead()).isSameAs(lead);
        assertThat(followUp.getCreatedFromActivity()).isNotNull();
        assertThat(followUp.getDueAt()).isEqualTo(dueAt);
        assertThat(followUp.getStatus()).isEqualTo(LeadFollowUpStatus.OPEN);
    }

    @Test
    void shouldCompleteOpenFollowUpWhenActivityReferencesFollowUp() {
        UUID leadId = UUID.randomUUID();
        UUID followUpId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        LeadActivity scheduledActivity = mock(LeadActivity.class);
        LeadFollowUp followUp = new LeadFollowUp(
            lead,
            scheduledActivity,
            Instant.parse("2026-05-30T09:00:00Z")
        );
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadFollowUpPort.findById(followUpId)).thenReturn(Optional.of(followUp));
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.logActivity(
            authentication(),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.CALL,
                "Completed follow-up call",
                "Customer answered.",
                Instant.parse("2026-05-30T08:30:00Z"),
                null,
                followUpId
            )
        );

        verify(leadFollowUpPort).save(followUp);
        assertThat(followUp.getStatus()).isEqualTo(LeadFollowUpStatus.COMPLETED);
        assertThat(followUp.getCompletedAt()).isEqualTo(Instant.parse("2026-05-30T08:30:00Z"));
        assertThat(followUp.getCompletedBy()).isSameAs(user);
        assertThat(followUp.getCompletionActivity()).isNotNull();
    }

    @Test
    void shouldCreateNewOpenFollowUpWhenCompletingFollowUpSchedulesNextFollowUp() {
        UUID leadId = UUID.randomUUID();
        UUID followUpId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        LeadActivity scheduledActivity = mock(LeadActivity.class);
        LeadFollowUp followUp = new LeadFollowUp(
            lead,
            scheduledActivity,
            Instant.parse("2026-05-30T09:00:00Z")
        );
        Instant completedAt = Instant.parse("2026-05-30T10:00:00Z");
        Instant nextDueAt = Instant.parse("2026-06-01T09:00:00Z");
        ArgumentCaptor<LeadFollowUp> followUpCaptor = ArgumentCaptor.forClass(LeadFollowUp.class);
        when(user.getRole()).thenReturn(UserRole.SALES);
        when(lead.getId()).thenReturn(leadId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadFollowUpPort.findById(followUpId)).thenReturn(Optional.of(followUp));
        when(leadActivityPort.save(any(LeadActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leadFollowUpPort.save(any(LeadFollowUp.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.logActivity(
            authentication(),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.CALL,
                "Completed and scheduled next follow-up",
                "Customer requested another callback.",
                completedAt,
                nextDueAt,
                followUpId
            )
        );

        verify(leadFollowUpPort, times(2)).save(followUpCaptor.capture());
        assertThat(followUp.getStatus()).isEqualTo(LeadFollowUpStatus.COMPLETED);
        assertThat(followUp.getCompletedAt()).isEqualTo(completedAt);
        assertThat(followUpCaptor.getAllValues())
            .anySatisfy(savedFollowUp -> {
                assertThat(savedFollowUp.getLead()).isSameAs(lead);
                assertThat(savedFollowUp.getDueAt()).isEqualTo(nextDueAt);
                assertThat(savedFollowUp.getStatus()).isEqualTo(LeadFollowUpStatus.OPEN);
                assertThat(savedFollowUp.getCreatedFromActivity()).isNotNull();
            });
    }

    @Test
    void shouldRejectFollowUpCompletionWhenFollowUpAlreadyCompleted() {
        UUID leadId = UUID.randomUUID();
        UUID followUpId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Lead lead = mock(Lead.class);
        LeadActivity scheduledActivity = mock(LeadActivity.class);
        LeadActivity completionActivity = mock(LeadActivity.class);
        LeadFollowUp followUp = new LeadFollowUp(
            lead,
            scheduledActivity,
            Instant.parse("2026-05-30T09:00:00Z")
        );
        followUp.complete(user, completionActivity, Instant.parse("2026-05-30T08:00:00Z"));
        when(lead.getId()).thenReturn(leadId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canLogActivity(user, lead)).thenReturn(true);
        when(leadFollowUpPort.findById(followUpId)).thenReturn(Optional.of(followUp));

        assertThatThrownBy(() -> service.logActivity(
            authentication(),
            leadId,
            new CreateLeadActivityCommand(
                LeadActivityType.NOTE,
                "Tried to complete again",
                null,
                Instant.parse("2026-05-30T09:00:00Z"),
                null,
                followUpId
            )
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);

        verify(leadActivityPort, never()).save(any());
        verify(leadFollowUpPort, never()).save(any());
    }

    private UsernamePasswordAuthenticationToken authentication() {
        return new UsernamePasswordAuthenticationToken(UUID.randomUUID().toString(), "local");
    }
}
