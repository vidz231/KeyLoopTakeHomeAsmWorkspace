package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.port.OnlineLeadEventPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class DefaultLeadRealtimeServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock OnlineLeadEventPort onlineLeadEventPort;
    @InjectMocks DefaultLeadRealtimeService service;

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldPublishAfterTransactionCommitsWhenLeadChanges() {
        Lead lead = leadWithActiveAssignee(UUID.randomUUID());
        TransactionSynchronizationManager.initSynchronization();

        service.publishStatusChanged(lead, LeadStatus.NEW, LeadStatus.CONTACTED);

        verifyNoInteractions(onlineLeadEventPort);
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);

        verify(onlineLeadEventPort).publish(any());
    }

    @Test
    void shouldSubscribeWithScalarUserContextWhenUserCanReadInbox() {
        UUID userId = UUID.randomUUID();
        UUID dealershipId = UUID.randomUUID();
        AppUser user = mock(AppUser.class);
        Dealership dealership = mock(Dealership.class);
        when(user.getId()).thenReturn(userId);
        when(user.getDealership()).thenReturn(dealership);
        when(user.getRole()).thenReturn(UserRole.MANAGER);
        when(dealership.getId()).thenReturn(dealershipId);
        when(authenticatedUserService.currentUser(any())).thenReturn(user);
        when(leadAccessPolicy.canReadInbox(user)).thenReturn(true);

        service.subscribe(null, event -> {});

        ArgumentCaptor<OnlineLeadEventPort.LeadEventSubscriber> subscriberCaptor =
            ArgumentCaptor.forClass(OnlineLeadEventPort.LeadEventSubscriber.class);
        verify(onlineLeadEventPort).subscribe(subscriberCaptor.capture());
        assertThat(subscriberCaptor.getValue().userId()).isEqualTo(userId);
        assertThat(subscriberCaptor.getValue().dealershipId()).isEqualTo(dealershipId);
        assertThat(subscriberCaptor.getValue().role()).isEqualTo(UserRole.MANAGER);
    }

    private Lead leadWithActiveAssignee(UUID assigneeId) {
        Dealership dealership = mock(Dealership.class);
        AppUser assignee = mock(AppUser.class);
        LeadAssignment assignment = mock(LeadAssignment.class);
        Lead lead = mock(Lead.class);
        when(dealership.getId()).thenReturn(UUID.randomUUID());
        when(assignee.getId()).thenReturn(assigneeId);
        when(assignment.getEndedAt()).thenReturn(null);
        when(assignment.getAssignedTo()).thenReturn(assignee);
        when(lead.getId()).thenReturn(UUID.randomUUID());
        when(lead.getDealership()).thenReturn(dealership);
        when(lead.getAssignments()).thenReturn(List.of(assignment));
        return lead;
    }
}
