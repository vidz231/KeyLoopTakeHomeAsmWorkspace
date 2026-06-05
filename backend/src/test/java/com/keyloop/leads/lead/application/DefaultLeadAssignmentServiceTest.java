package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.AssignLeadCommand;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.LeadAssignmentPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultLeadAssignmentServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock AppUserPort appUserPort;
    @Mock LeadAssignmentPort leadAssignmentPort;
    @Mock LeadResponseMapper mapper;
    @Mock LeadRealtimeService leadRealtimeService;
    @InjectMocks DefaultLeadAssignmentService service;

    @Test
    void shouldCreateAssignmentHistoryWhenManagerAssignsLead() {
        UUID dealershipId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        Dealership dealership = mock(Dealership.class);
        AppUser manager = user(UserRole.MANAGER, dealership, UUID.randomUUID());
        AppUser assignee = user(UserRole.SALES, dealership, assigneeId);
        Lead lead = mock(Lead.class);

        when(dealership.getId()).thenReturn(dealershipId);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getAssignments()).thenReturn(new ArrayList<>());
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canAssignLead(manager, lead)).thenReturn(true);
        when(appUserPort.findActiveByIdAndDealership(assigneeId, dealershipId)).thenReturn(Optional.of(assignee));
        when(leadAssignmentPort.findActiveByLeadIdForUpdate(leadId)).thenReturn(Optional.empty());
        when(leadAssignmentPort.save(any(LeadAssignment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.assignLead(
            new UsernamePasswordAuthenticationToken(manager.getId().toString(), "local"),
            leadId,
            new AssignLeadCommand(assigneeId)
        );

        verify(leadAssignmentPort).save(any(LeadAssignment.class));
        verify(lead).touchLead();
        verify(leadPort).save(lead);
    }

    @Test
    void shouldTargetPreviousAndNewAssigneesWhenAssignmentChanges() {
        UUID dealershipId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        UUID previousAssigneeId = UUID.randomUUID();
        UUID newAssigneeId = UUID.randomUUID();
        Dealership dealership = mock(Dealership.class);
        AppUser manager = user(UserRole.MANAGER, dealership, UUID.randomUUID());
        AppUser previousAssignee = user(UserRole.SALES, dealership, previousAssigneeId);
        AppUser newAssignee = user(UserRole.SALES, dealership, newAssigneeId);
        Lead lead = mock(Lead.class);
        LeadAssignment previousAssignment = mock(LeadAssignment.class);

        when(dealership.getId()).thenReturn(dealershipId);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getAssignments()).thenReturn(new ArrayList<>());
        when(previousAssignment.getAssignedTo()).thenReturn(previousAssignee);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canAssignLead(manager, lead)).thenReturn(true);
        when(appUserPort.findActiveByIdAndDealership(newAssigneeId, dealershipId)).thenReturn(Optional.of(newAssignee));
        when(leadAssignmentPort.findActiveByLeadIdForUpdate(leadId)).thenReturn(Optional.of(previousAssignment));
        when(leadAssignmentPort.save(any(LeadAssignment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.assignLead(
            new UsernamePasswordAuthenticationToken(manager.getId().toString(), "local"),
            leadId,
            new AssignLeadCommand(newAssigneeId)
        );

        verify(previousAssignment).end(any());
        verify(leadAssignmentPort).flush();
        verify(leadRealtimeService).publishAssignmentChanged(lead, previousAssigneeId, newAssigneeId);
    }

    @Test
    void shouldRejectAssignmentWhenAssigneeIsInactiveOutsideDealershipOrMissing() {
        UUID dealershipId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        Dealership dealership = mock(Dealership.class);
        AppUser manager = user(UserRole.MANAGER, dealership, UUID.randomUUID());
        Lead lead = mock(Lead.class);

        when(dealership.getId()).thenReturn(dealershipId);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canAssignLead(manager, lead)).thenReturn(true);
        when(appUserPort.findActiveByIdAndDealership(assigneeId, dealershipId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignLead(
            new UsernamePasswordAuthenticationToken(manager.getId().toString(), "local"),
            leadId,
            new AssignLeadCommand(assigneeId)
        ))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Assignee not found")
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldRejectAssignmentWhenAssigneeIsNotSales() {
        UUID dealershipId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        Dealership dealership = mock(Dealership.class);
        AppUser manager = user(UserRole.MANAGER, dealership, UUID.randomUUID());
        AppUser assignee = user(UserRole.MANAGER, dealership, assigneeId);
        Lead lead = mock(Lead.class);

        when(dealership.getId()).thenReturn(dealershipId);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canAssignLead(manager, lead)).thenReturn(true);
        when(appUserPort.findActiveByIdAndDealership(assigneeId, dealershipId)).thenReturn(Optional.of(assignee));

        assertThatThrownBy(() -> service.assignLead(
            new UsernamePasswordAuthenticationToken(manager.getId().toString(), "local"),
            leadId,
            new AssignLeadCommand(assigneeId)
        ))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Lead can only be assigned to a salesperson")
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private AppUser user(UserRole role, Dealership dealership, UUID userId) {
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }
}
