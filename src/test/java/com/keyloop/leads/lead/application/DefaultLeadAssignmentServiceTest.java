package com.keyloop.leads.lead.application;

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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class DefaultLeadAssignmentServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock AppUserPort appUserPort;
    @Mock LeadAssignmentPort leadAssignmentPort;
    @Mock LeadResponseMapper mapper;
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

    private AppUser user(UserRole role, Dealership dealership, UUID userId) {
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }
}
