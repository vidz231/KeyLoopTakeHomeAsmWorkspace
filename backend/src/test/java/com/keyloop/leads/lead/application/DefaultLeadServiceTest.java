package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CustomerCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.DashboardSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.UpdateLeadStatusCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.VehicleCommand;
import com.keyloop.leads.lead.application.port.CampaignPort;
import com.keyloop.leads.lead.application.port.CustomerPort;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadClosureRequestPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.application.port.LeadPort.LeadDashboardCounts;
import com.keyloop.leads.lead.application.port.LeadSourcePort;
import com.keyloop.leads.lead.application.port.VehiclePort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Customer;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadPriority;
import com.keyloop.leads.lead.domain.LeadSource;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.lead.domain.Vehicle;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DefaultLeadServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadPort leadPort;
    @Mock CustomerPort customerPort;
    @Mock VehiclePort vehiclePort;
    @Mock LeadSourcePort leadSourcePort;
    @Mock CampaignPort campaignPort;
    @Mock LeadActivityPort leadActivityPort;
    @Mock LeadFollowUpPort leadFollowUpPort;
    @Mock LeadClosureRequestPort leadClosureRequestPort;
    @Mock LeadResponseMapper mapper;
    @Mock LeadStatusNotificationService leadStatusNotificationService;
    @Mock LeadClosureRequestNotificationService leadClosureRequestNotificationService;
    @Mock LeadRealtimeService leadRealtimeService;
    @InjectMocks DefaultLeadService service;

    @Test
    void shouldReturnAssignedLeadsWhenSalespersonRequestsInbox() {
        AppUser salesperson = user(UserRole.SALES);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadAccessPolicy.canReadInbox(salesperson)).thenReturn(true);
        when(leadPort.searchInbox(any(), any(), eq(true), any(), any(), any(), any(), anyBoolean(), anyBoolean(), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        service.listLeads(authentication(salesperson), null, null, null, null, false, false, null, 0, 20);

        verify(leadPort).searchInbox(any(), any(), eq(true), any(), any(), any(), any(), eq(false), eq(false), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldReturnDealershipLeadsWhenManagerRequestsInbox() {
        AppUser manager = user(UserRole.MANAGER);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadAccessPolicy.canReadInbox(manager)).thenReturn(true);
        when(leadPort.searchInbox(any(), any(), eq(false), any(), any(), any(), any(), anyBoolean(), anyBoolean(), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        service.listLeads(authentication(manager), null, null, null, null, false, false, null, 0, 20);

        verify(leadPort).searchInbox(any(), any(), eq(false), any(), any(), any(), any(), eq(false), eq(false), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldFilterDueFollowUpsWhenDueFilterRequested() {
        AppUser manager = user(UserRole.MANAGER);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadAccessPolicy.canReadInbox(manager)).thenReturn(true);
        when(leadPort.searchInbox(any(), any(), eq(false), any(), any(), any(), any(), eq(true), anyBoolean(), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        service.listLeads(authentication(manager), null, null, null, null, true, false, null, 0, 20);

        verify(leadPort).searchInbox(any(), any(), eq(false), any(), any(), any(), any(), eq(true), eq(false), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldFilterPendingClosureRequestsWhenClosurePendingFilterRequested() {
        AppUser manager = user(UserRole.MANAGER);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadAccessPolicy.canReadInbox(manager)).thenReturn(true);
        when(leadPort.searchInbox(any(), any(), eq(false), any(), any(), any(), any(), anyBoolean(), eq(true), any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of()));

        service.listLeads(authentication(manager), null, null, null, null, false, true, null, 0, 20);

        verify(leadPort).searchInbox(any(), any(), eq(false), any(), any(), any(), any(), eq(false), eq(true), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldOrderActivitiesChronologicallyWhenLeadDetailsRequested() {
        UUID leadId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        Lead lead = mock(Lead.class);
        LeadActivity first = mock(LeadActivity.class);
        LeadActivity second = mock(LeadActivity.class);
        List<LeadActivity> ordered = List.of(first, second);

        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canReadLead(salesperson, lead)).thenReturn(true);
        when(leadActivityPort.findTimelineByLeadId(leadId)).thenReturn(ordered);
        when(leadFollowUpPort.findByLeadIdForDetail(leadId)).thenReturn(List.of());
        when(leadClosureRequestPort.findPendingByLeadId(leadId)).thenReturn(Optional.empty());

        service.leadDetail(authentication(salesperson), leadId);

        verify(mapper).detail(lead, ordered, List.of(), null);
    }

    @Test
    void shouldReuseExistingCustomerWhenEmailMatchesWithinDealership() {
        AppUser website = user(UserRole.WEBSITE_INTEGRATION);
        Customer existingCustomer = mock(Customer.class);
        Vehicle vehicle = mock(Vehicle.class);
        LeadSource source = mock(LeadSource.class);
        ArgumentCaptor<Lead> leadCaptor = ArgumentCaptor.forClass(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(website);
        when(leadAccessPolicy.canCreateLead(website)).thenReturn(true);
        when(leadSourcePort.findActiveByCode("WEB")).thenReturn(Optional.of(source));
        when(customerPort.findByDealershipAndEmail(website.getDealership().getId(), "sam@example.com"))
            .thenReturn(Optional.of(existingCustomer));
        when(vehiclePort.save(any(Vehicle.class))).thenReturn(vehicle);
        when(leadPort.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createLead(authentication(website), new CreateLeadCommand(
            new CustomerCommand("Sam", "Taylor", "sam@example.com", "+441111111111"),
            new VehicleCommand(null, "BMW", "i4", 2025, null),
            "WEB",
            null,
            LeadPriority.HIGH,
            "Interested in a test drive.",
            Instant.parse("2026-05-29T09:00:00Z")
        ));

        verify(leadPort).save(leadCaptor.capture());
        assertThat(leadCaptor.getValue().getCustomer()).isSameAs(existingCustomer);
    }

    @Test
    void shouldDefaultPriorityAndReceivedAtWhenCreateLeadOmitsOptionalValues() {
        AppUser website = user(UserRole.WEBSITE_INTEGRATION);
        Customer customer = mock(Customer.class);
        Vehicle vehicle = mock(Vehicle.class);
        LeadSource source = mock(LeadSource.class);
        ArgumentCaptor<Lead> leadCaptor = ArgumentCaptor.forClass(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(website);
        when(leadAccessPolicy.canCreateLead(website)).thenReturn(true);
        when(leadSourcePort.findActiveByCode("WEB")).thenReturn(Optional.of(source));
        when(customerPort.save(any(Customer.class))).thenReturn(customer);
        when(vehiclePort.save(any(Vehicle.class))).thenReturn(vehicle);
        when(leadPort.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createLead(authentication(website), new CreateLeadCommand(
            new CustomerCommand("Morgan", "Chen", null, "+445555555555"),
            new VehicleCommand(null, "Mercedes-Benz", "EQA", 2025, null),
            "web",
            null,
            null,
            "Interested in an EV test drive.",
            null
        ));

        verify(leadPort).save(leadCaptor.capture());
        Lead savedLead = leadCaptor.getValue();
        assertThat(savedLead.getPriority()).isEqualTo(LeadPriority.NORMAL);
        assertThat(savedLead.getReceivedAt()).isNotNull();
    }

    @Test
    void shouldPublishLeadChangedEventWhenLeadCreated() {
        AppUser website = user(UserRole.WEBSITE_INTEGRATION);
        Customer customer = mock(Customer.class);
        Vehicle vehicle = mock(Vehicle.class);
        LeadSource source = mock(LeadSource.class);
        ArgumentCaptor<Lead> leadCaptor = ArgumentCaptor.forClass(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(website);
        when(leadAccessPolicy.canCreateLead(website)).thenReturn(true);
        when(leadSourcePort.findActiveByCode("WEB")).thenReturn(Optional.of(source));
        when(customerPort.save(any(Customer.class))).thenReturn(customer);
        when(vehiclePort.save(any(Vehicle.class))).thenReturn(vehicle);
        when(leadPort.save(any(Lead.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createLead(authentication(website), new CreateLeadCommand(
            new CustomerCommand("Morgan", "Chen", null, "+445555555555"),
            new VehicleCommand(null, "Mercedes-Benz", "EQA", 2025, null),
            "WEB",
            null,
            LeadPriority.HIGH,
            "Interested in an EV test drive.",
            Instant.parse("2026-05-29T09:00:00Z")
        ));

        verify(leadPort).save(leadCaptor.capture());
        verify(leadRealtimeService).publishLeadCreated(leadCaptor.getValue());
    }

    @Test
    void shouldCreateStatusChangeActivityWhenStatusChanges() {
        UUID leadId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = mock(Lead.class);
        ArgumentCaptor<LeadActivity> activityCaptor = ArgumentCaptor.forClass(LeadActivity.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(manager, lead)).thenReturn(true);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getStatus()).thenReturn(LeadStatus.NEW, LeadStatus.CONTACTED);

        service.updateStatus(
            authentication(manager),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.CONTACTED, "Customer replied by email")
        );

        verify(lead).updateStatus(LeadStatus.CONTACTED);
        verify(leadPort).save(lead);
        verify(leadActivityPort).save(activityCaptor.capture());
        LeadActivity activity = activityCaptor.getValue();
        assertThat(activity.getType()).isEqualTo(LeadActivityType.STATUS_CHANGE);
        assertThat(activity.getPreviousStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(activity.getNewStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(activity.getNotes()).isEqualTo("Customer replied by email");
        assertThat(activity.getSummary()).isEqualTo("Status changed from NEW to CONTACTED");
        verify(leadStatusNotificationService).notifyStatusChanged(manager, lead, LeadStatus.NEW);
        verify(leadRealtimeService).publishStatusChanged(lead, LeadStatus.NEW, LeadStatus.CONTACTED);
    }

    @Test
    void shouldPersistStatusActivityWhenStatusIsUpdated() {
        UUID leadId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = mock(Lead.class);
        ArgumentCaptor<LeadActivity> activityCaptor = ArgumentCaptor.forClass(LeadActivity.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(manager, lead)).thenReturn(true);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getStatus()).thenReturn(LeadStatus.QUALIFIED, LeadStatus.APPOINTMENT_SET);

        service.updateStatus(
            authentication(manager),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.APPOINTMENT_SET, null)
        );

        verify(leadActivityPort).save(activityCaptor.capture());
        assertThat(activityCaptor.getValue().getType()).isEqualTo(LeadActivityType.STATUS_CHANGE);
        assertThat(activityCaptor.getValue().getSummary()).isEqualTo("Status changed from QUALIFIED to APPOINTMENT_SET");
    }

    @Test
    void shouldNotPersistStatusActivityWhenStatusUpdateIsForbidden() {
        UUID leadId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        Lead lead = mock(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(salesperson, lead)).thenReturn(false);

        assertThatThrownBy(() -> service.updateStatus(
            authentication(salesperson),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.CONTACTED, null)
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);

        verify(lead, never()).updateStatus(any());
        verify(leadActivityPort, never()).save(any(LeadActivity.class));
    }

    @Test
    void shouldIncludePreviousAndNewStatusWhenStatusActivityIsCreated() {
        Lead lead = mock(Lead.class);
        AppUser manager = user(UserRole.MANAGER);
        LeadActivity activity = LeadActivity.statusChange(
            lead,
            manager,
            LeadStatus.CONTACTED,
            LeadStatus.CLOSED_LOST,
            null,
            Instant.parse("2026-06-05T10:00:00Z")
        );

        assertThat(activity.getType()).isEqualTo(LeadActivityType.STATUS_CHANGE);
        assertThat(activity.getPreviousStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(activity.getNewStatus()).isEqualTo(LeadStatus.CLOSED_LOST);
        assertThat(activity.getSummary()).isEqualTo("Status changed from CONTACTED to CLOSED_LOST");
        assertThat(activity.getNotes()).isNull();
    }

    @Test
    void shouldAllowStatusUpdateWhenManagerOrAdminRequestsManualStatusChange() {
        UUID leadId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = mock(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(manager, lead)).thenReturn(true);
        when(lead.getStatus()).thenReturn(LeadStatus.CLOSED_WON, LeadStatus.CONTACTED);

        service.updateStatus(
            authentication(manager),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.CONTACTED, "Manager reopened after customer re-engaged")
        );

        verify(lead).updateStatus(LeadStatus.CONTACTED);
        verify(leadPort).save(lead);
        verify(leadActivityPort).save(any(LeadActivity.class));
        verify(leadStatusNotificationService).notifyStatusChanged(manager, lead, LeadStatus.CLOSED_WON);
        verify(leadRealtimeService).publishStatusChanged(lead, LeadStatus.CLOSED_WON, LeadStatus.CONTACTED);
    }

    @Test
    void shouldSkipStatusChangeActivityWhenStatusIsUnchanged() {
        UUID leadId = UUID.randomUUID();
        AppUser manager = user(UserRole.MANAGER);
        Lead lead = mock(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(manager, lead)).thenReturn(true);
        when(lead.getId()).thenReturn(leadId);
        when(lead.getStatus()).thenReturn(LeadStatus.CONTACTED);
        when(leadActivityPort.findTimelineByLeadId(leadId)).thenReturn(List.of());

        service.updateStatus(
            authentication(manager),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.CONTACTED, "No change")
        );

        verify(lead, never()).updateStatus(LeadStatus.CONTACTED);
        verify(leadPort, never()).save(lead);
        verify(leadActivityPort, never()).save(any(LeadActivity.class));
        verify(leadStatusNotificationService, never()).notifyStatusChanged(any(), any(), any());
        verify(leadRealtimeService, never()).publishStatusChanged(any(), any(), any());
    }

    @Test
    void shouldRejectLeadCreationWhenCallerCannotCreateWebsiteLead() {
        AppUser salesperson = user(UserRole.SALES);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadAccessPolicy.canCreateLead(salesperson)).thenReturn(false);

        assertThatThrownBy(() -> service.createLead(authentication(salesperson), new CreateLeadCommand(
            new CustomerCommand("Sam", "Taylor", "sam@example.com", "+441111111111"),
            new VehicleCommand(null, "BMW", "i4", 2025, null),
            "WEB",
            null,
            LeadPriority.HIGH,
            "Interested in a test drive.",
            Instant.parse("2026-05-29T09:00:00Z")
        )))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldCountDashboardSummaryWhenLeadScopeIsApplied() {
        AppUser manager = user(UserRole.MANAGER);
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(leadAccessPolicy.canReadInbox(manager)).thenReturn(true);
        when(leadPort.dashboardCounts(any(), any(), eq(false), any()))
            .thenReturn(new LeadDashboardCounts(3, 2, 1, 1, 0, 2));

        DashboardSummaryResponse response = service.dashboardSummary(authentication(manager));

        assertThat(response.totalLeads()).isEqualTo(3);
        assertThat(response.newLeads()).isEqualTo(2);
        assertThat(response.contactedLeads()).isEqualTo(1);
        assertThat(response.unassignedLeads()).isEqualTo(1);
        assertThat(response.followUpsDue()).isEqualTo(0);
        assertThat(response.closureRequestsPending()).isEqualTo(2);
        verify(leadPort).dashboardCounts(any(), any(), eq(false), any());
    }

    @Test
    void shouldCountOpenDueFollowUpsWhenDashboardSummaryRequested() {
        AppUser salesperson = user(UserRole.SALES);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadAccessPolicy.canReadInbox(salesperson)).thenReturn(true);
        when(leadPort.dashboardCounts(any(), any(), eq(true), any()))
            .thenReturn(new LeadDashboardCounts(4, 1, 2, 0, 2, 0));

        DashboardSummaryResponse response = service.dashboardSummary(authentication(salesperson));

        assertThat(response.followUpsDue()).isEqualTo(2);
        verify(leadPort).dashboardCounts(any(), any(), eq(true), any());
    }

    @Test
    void shouldRejectStatusChangeWhenUserCannotUpdateLead() {
        UUID leadId = UUID.randomUUID();
        AppUser salesperson = user(UserRole.SALES);
        Lead lead = mock(Lead.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(salesperson);
        when(leadPort.findById(leadId)).thenReturn(Optional.of(lead));
        when(leadAccessPolicy.canUpdateStatus(salesperson, lead)).thenReturn(false);

        assertThatThrownBy(() -> service.updateStatus(
            authentication(salesperson),
            leadId,
            new UpdateLeadStatusCommand(LeadStatus.CONTACTED, "Unauthorized")
        ))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.FORBIDDEN);

        verify(lead, never()).updateStatus(any());
        verify(leadPort, never()).save(any());
        verify(leadActivityPort, never()).save(any());
        verify(leadStatusNotificationService, never()).notifyStatusChanged(any(), any(), any());
        verify(leadRealtimeService, never()).publishStatusChanged(any(), any(), any());
    }

    @Test
    void shouldRejectCrossDealershipCampaignWhenCreatingLead() {
        UUID campaignId = UUID.randomUUID();
        AppUser website = user(UserRole.WEBSITE_INTEGRATION);
        LeadSource source = mock(LeadSource.class);
        when(authenticatedUserService.currentUser(any())).thenReturn(website);
        when(leadAccessPolicy.canCreateLead(website)).thenReturn(true);
        when(leadSourcePort.findActiveByCode("WEB")).thenReturn(Optional.of(source));
        when(campaignPort.findByIdAndDealership(campaignId, website.getDealership().getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createLead(authentication(website), new CreateLeadCommand(
            new CustomerCommand("Sam", "Taylor", "sam@example.com", "+441111111111"),
            new VehicleCommand(null, "BMW", "i4", 2025, null),
            "WEB",
            campaignId,
            LeadPriority.HIGH,
            "Interested in a test drive.",
            Instant.parse("2026-05-29T09:00:00Z")
        )))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Unknown campaign")
            .extracting(exception -> ((ResponseStatusException) exception).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private AppUser user(UserRole role) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(UUID.randomUUID());
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(UUID.randomUUID());
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private UsernamePasswordAuthenticationToken authentication(AppUser user) {
        return new UsernamePasswordAuthenticationToken(user.getId().toString(), "local");
    }
}
