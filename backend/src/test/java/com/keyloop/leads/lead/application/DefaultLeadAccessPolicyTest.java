package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DefaultLeadAccessPolicyTest {

    private final DefaultLeadAccessPolicy policy = new DefaultLeadAccessPolicy();

    @Test
    void shouldReturnAssignedLeadsWhenSalespersonRequestsInbox() {
        UUID dealershipId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES, dealershipId, UUID.randomUUID());
        Lead lead = lead(dealershipId, activeAssignment(salesperson));

        assertThat(policy.canReadInbox(salesperson)).isTrue();
        assertThat(policy.canReadLead(salesperson, lead)).isTrue();
    }

    @Test
    void shouldReturnDealershipLeadsWhenManagerRequestsInbox() {
        UUID dealershipId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER, dealershipId, UUID.randomUUID());
        Lead lead = lead(dealershipId);

        assertThat(policy.canReadInbox(manager)).isTrue();
        assertThat(policy.canReadLead(manager, lead)).isTrue();
    }

    @Test
    void shouldRejectLeadAccessWhenUserOutsideDealership() {
        AppUser manager = user(UserRole.MANAGER, UUID.randomUUID(), UUID.randomUUID());
        Lead lead = lead(UUID.randomUUID());

        assertThat(policy.canReadLead(manager, lead)).isFalse();
    }

    @Test
    void shouldRejectStatusUpdateWhenSalespersonRequestsManualStatusChange() {
        UUID dealershipId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES, dealershipId, UUID.randomUUID());
        Lead lead = lead(dealershipId, activeAssignment(salesperson));

        assertThat(policy.canUpdateStatus(salesperson, lead)).isFalse();
    }

    @Test
    void shouldAllowStatusUpdateWhenManagerOrAdminRequestsManualStatusChange() {
        UUID dealershipId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER, dealershipId, UUID.randomUUID());
        AppUser admin = user(UserRole.ADMIN, dealershipId, UUID.randomUUID());
        Lead lead = lead(dealershipId);

        assertThat(policy.canUpdateStatus(manager, lead)).isTrue();
        assertThat(policy.canUpdateStatus(admin, lead)).isTrue();
    }

    private AppUser user(UserRole role, UUID dealershipId, UUID userId) {
        Dealership dealership = mock(Dealership.class);
        when(dealership.getId()).thenReturn(dealershipId);
        AppUser user = mock(AppUser.class);
        when(user.getId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private Lead lead(UUID dealershipId, LeadAssignment... assignments) {
        Dealership dealership = mock(Dealership.class);
        when(dealership.getId()).thenReturn(dealershipId);
        Lead lead = mock(Lead.class);
        when(lead.getDealership()).thenReturn(dealership);
        when(lead.getAssignments()).thenReturn(List.of(assignments));
        return lead;
    }

    private LeadAssignment activeAssignment(AppUser user) {
        LeadAssignment assignment = mock(LeadAssignment.class);
        when(assignment.getEndedAt()).thenReturn(null);
        when(assignment.getAssignedTo()).thenReturn(user);
        return assignment;
    }
}
