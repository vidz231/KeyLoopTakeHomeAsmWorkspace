package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReviewLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadClosureRequestPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadClosureDecision;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.List;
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
class DefaultLeadClosureRequestServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock LeadClosureRequestPort leadClosureRequestPort;
    @Mock LeadActivityPort leadActivityPort;
    @Mock LeadFollowUpPort leadFollowUpPort;
    @Mock LeadResponseMapper mapper;
    @Mock LeadStatusNotificationService leadStatusNotificationService;
    @Mock LeadClosureRequestNotificationService leadClosureRequestNotificationService;
    @Mock LeadRealtimeService leadRealtimeService;
    @InjectMocks DefaultLeadClosureRequestService service;

    @Test
    void shouldCreatePendingClosureRequestWhenSalespersonRequestsClosedStatus() {
        UUID leadId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        Lead lead = lead(leadId, LeadStatus.CONTACTED);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canRequestClosure(salesperson, lead)).thenReturn(true);
        when(leadClosureRequestPort.findPendingByLeadId(leadId)).thenReturn(Optional.empty());
        when(leadClosureRequestPort.save(any(LeadClosureRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.requestClosure(
            authentication(salesperson),
            leadId,
            new CreateLeadClosureRequestCommand(LeadStatus.CLOSED_WON, "Customer signed purchase agreement")
        );

        ArgumentCaptor<LeadClosureRequest> requestCaptor = ArgumentCaptor.forClass(LeadClosureRequest.class);
        verify(leadClosureRequestPort).save(requestCaptor.capture());
        LeadClosureRequest request = requestCaptor.getValue();
        assertThat(request.getLead()).isSameAs(lead);
        assertThat(request.getRequestedBy()).isSameAs(salesperson);
        assertThat(request.getRequestedStatus()).isEqualTo(LeadStatus.CLOSED_WON);
        assertThat(request.getReason()).isEqualTo("Customer signed purchase agreement");
        assertThat(request.getStatus()).isEqualTo(LeadClosureRequestStatus.PENDING);
        verify(lead, never()).updateStatus(any());
        verify(lead).touchLead();
        verify(leadPort).save(lead);
        verify(leadClosureRequestNotificationService).notifyClosureRequested(salesperson, request);
        verify(leadRealtimeService).publishClosureRequested(lead);
    }

    @Test
    void shouldRejectClosureRequestWhenLeadAlreadyHasPendingRequest() {
        UUID leadId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        Lead lead = lead(leadId, LeadStatus.CONTACTED);
        LeadClosureRequest pending = mock(LeadClosureRequest.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canRequestClosure(salesperson, lead)).thenReturn(true);
        when(leadClosureRequestPort.findPendingByLeadId(leadId)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> service.requestClosure(
            authentication(salesperson),
            leadId,
            new CreateLeadClosureRequestCommand(LeadStatus.CLOSED_LOST, "Customer bought elsewhere")
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.CONFLICT);

        verify(leadClosureRequestPort, never()).save(any());
        verify(lead, never()).updateStatus(any());
    }

    @Test
    void shouldApproveClosureRequestWhenManagerApproves() {
        UUID leadId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = lead(leadId, LeadStatus.APPOINTMENT_SET);
        LeadClosureRequest request = new LeadClosureRequest(
            lead,
            salesperson,
            LeadStatus.CLOSED_WON,
            "Customer signed purchase agreement"
        );
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canReviewClosure(manager, lead)).thenReturn(true);
        when(leadClosureRequestPort.findById(requestId)).thenReturn(Optional.of(request));
        when(leadClosureRequestPort.findPendingByLeadId(leadId)).thenReturn(Optional.empty());
        when(leadActivityPort.findTimelineByLeadId(leadId)).thenReturn(List.of());
        when(leadFollowUpPort.findByLeadIdForDetail(leadId)).thenReturn(List.of());
        when(mapper.detail(lead, List.of(), List.of(), null)).thenReturn(mock(LeadDetailResponse.class));

        service.reviewClosureRequest(
            authentication(manager),
            leadId,
            requestId,
            new ReviewLeadClosureRequestCommand(LeadClosureDecision.APPROVE, "Reviewed signed order")
        );

        verify(lead).updateStatus(LeadStatus.CLOSED_WON);
        verify(leadPort).save(lead);
        ArgumentCaptor<LeadActivity> activityCaptor = ArgumentCaptor.forClass(LeadActivity.class);
        verify(leadActivityPort).save(activityCaptor.capture());
        assertThat(activityCaptor.getValue().getType()).isEqualTo(LeadActivityType.STATUS_CHANGE);
        assertThat(activityCaptor.getValue().getPreviousStatus()).isEqualTo(LeadStatus.APPOINTMENT_SET);
        assertThat(activityCaptor.getValue().getNewStatus()).isEqualTo(LeadStatus.CLOSED_WON);
        assertThat(request.getStatus()).isEqualTo(LeadClosureRequestStatus.APPROVED);
        assertThat(request.getReviewedBy()).isSameAs(manager);
        assertThat(request.getReviewerNote()).isEqualTo("Reviewed signed order");
        verify(leadClosureRequestPort).save(request);
        verify(leadStatusNotificationService).notifyStatusChanged(manager, lead, LeadStatus.APPOINTMENT_SET);
        verify(leadClosureRequestNotificationService).notifyClosureDecided(manager, request);
        verify(leadRealtimeService).publishStatusChanged(lead, LeadStatus.APPOINTMENT_SET, LeadStatus.CLOSED_WON);
        verify(leadRealtimeService).publishClosureRequestDecided(lead);
    }

    @Test
    void shouldRejectClosureRequestWhenManagerRejects() {
        UUID leadId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = lead(leadId, LeadStatus.QUALIFIED);
        LeadClosureRequest request = new LeadClosureRequest(
            lead,
            salesperson,
            LeadStatus.CLOSED_LOST,
            "Customer is not buying this month"
        );
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canReviewClosure(manager, lead)).thenReturn(true);
        when(leadClosureRequestPort.findById(requestId)).thenReturn(Optional.of(request));
        when(leadClosureRequestPort.findPendingByLeadId(leadId)).thenReturn(Optional.empty());
        when(leadActivityPort.findTimelineByLeadId(leadId)).thenReturn(List.of());
        when(leadFollowUpPort.findByLeadIdForDetail(leadId)).thenReturn(List.of());
        when(mapper.detail(lead, List.of(), List.of(), null)).thenReturn(mock(LeadDetailResponse.class));

        service.reviewClosureRequest(
            authentication(manager),
            leadId,
            requestId,
            new ReviewLeadClosureRequestCommand(LeadClosureDecision.REJECT, "Need a follow-up appointment first")
        );

        verify(lead, never()).updateStatus(any());
        verify(lead).touchLead();
        verify(leadPort).save(lead);
        verify(leadActivityPort, never()).save(any());
        assertThat(request.getStatus()).isEqualTo(LeadClosureRequestStatus.REJECTED);
        assertThat(request.getReviewerNote()).isEqualTo("Need a follow-up appointment first");
        verify(leadClosureRequestPort).save(request);
        verify(leadStatusNotificationService, never()).notifyStatusChanged(any(), any(), any());
        verify(leadClosureRequestNotificationService).notifyClosureDecided(manager, request);
        verify(leadRealtimeService, never()).publishStatusChanged(any(), any(), any());
        verify(leadRealtimeService).publishClosureRequestDecided(lead);
    }

    private AppUser user(UserRole role) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(UUID.randomUUID());
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(UUID.randomUUID());
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDisplayName()).thenReturn(role.name());
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private Lead lead(UUID leadId, LeadStatus status) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(UUID.randomUUID());
        Lead lead = mock(Lead.class);
        lenient().when(lead.getId()).thenReturn(leadId);
        lenient().when(lead.getStatus()).thenReturn(status);
        lenient().when(lead.getDealership()).thenReturn(dealership);
        return lead;
    }

    private UsernamePasswordAuthenticationToken authentication(AppUser user) {
        return new UsernamePasswordAuthenticationToken(user.getId().toString(), "local");
    }
}
