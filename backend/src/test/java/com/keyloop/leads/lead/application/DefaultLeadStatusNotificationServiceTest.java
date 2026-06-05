package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadStatusChangedNotification;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Customer;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.lead.domain.Vehicle;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultLeadStatusNotificationServiceTest {

    private static final UUID DEALERSHIP_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID LEAD_ID = UUID.fromString("70000000-0000-0000-0000-000000000001");
    private static final UUID ACTOR_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID MANAGER_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");
    private static final UUID UNASSIGNED_SALES_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

    @Mock AppUserPort appUserPort;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock OnlineLeadNotificationPort onlineLeadNotificationPort;
    @InjectMocks DefaultLeadStatusNotificationService service;

    @Test
    void shouldSendStatusNotificationToOnlineUsersWithLeadAccessWhenStatusChanges() {
        AppUser actor = user(ACTOR_ID, UserRole.SALES);
        AppUser manager = user(MANAGER_ID, UserRole.MANAGER);
        AppUser unassignedSalesperson = user(UNASSIGNED_SALES_ID, UserRole.SALES);
        Lead lead = lead(LeadStatus.CONTACTED);
        when(onlineLeadNotificationPort.onlineUserIds()).thenReturn(Set.of(ACTOR_ID, MANAGER_ID, UNASSIGNED_SALES_ID));
        when(appUserPort.findActiveByIdAndDealership(MANAGER_ID, DEALERSHIP_ID)).thenReturn(Optional.of(manager));
        when(appUserPort.findActiveByIdAndDealership(UNASSIGNED_SALES_ID, DEALERSHIP_ID)).thenReturn(Optional.of(unassignedSalesperson));
        when(leadAccessPolicy.canReadLead(manager, lead)).thenReturn(true);
        when(leadAccessPolicy.canReadLead(unassignedSalesperson, lead)).thenReturn(false);

        service.notifyStatusChanged(actor, lead, LeadStatus.NEW);

        ArgumentCaptor<LeadStatusChangedNotification> notificationCaptor =
            ArgumentCaptor.forClass(LeadStatusChangedNotification.class);
        verify(onlineLeadNotificationPort).send(eq(MANAGER_ID), notificationCaptor.capture());
        verify(onlineLeadNotificationPort, never()).send(eq(ACTOR_ID), notificationCaptor.capture());
        verify(onlineLeadNotificationPort, never()).send(eq(UNASSIGNED_SALES_ID), notificationCaptor.capture());
        LeadStatusChangedNotification notification = notificationCaptor.getValue();
        assertThat(notification.type()).isEqualTo("LEAD_STATUS_CHANGED");
        assertThat(notification.leadId()).isEqualTo(LEAD_ID);
        assertThat(notification.customerDisplayName()).isEqualTo("Sam Taylor");
        assertThat(notification.vehicleDisplayName()).isEqualTo("2025 BMW i4");
        assertThat(notification.previousStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(notification.newStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(notification.actorUserId()).isEqualTo(ACTOR_ID);
        assertThat(notification.actorDisplayName()).isEqualTo("Alice Sales");
        assertThat(notification.changedAt()).isNotNull();
    }

    @Test
    void shouldSkipStatusNotificationWhenOnlyActorIsOnline() {
        AppUser actor = user(ACTOR_ID, UserRole.SALES);
        Lead lead = lead(LeadStatus.CONTACTED);
        when(onlineLeadNotificationPort.onlineUserIds()).thenReturn(Set.of(ACTOR_ID));

        service.notifyStatusChanged(actor, lead, LeadStatus.NEW);

        verifyNoInteractions(appUserPort, leadAccessPolicy);
        verify(onlineLeadNotificationPort, never()).send(eq(ACTOR_ID), org.mockito.ArgumentMatchers.any());
    }

    private AppUser user(UUID userId, UserRole role) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(DEALERSHIP_ID);
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDisplayName()).thenReturn(userId.equals(ACTOR_ID) ? "Alice Sales" : "Mia Manager");
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private Lead lead(LeadStatus status) {
        Dealership dealership = mock(Dealership.class);
        Customer customer = mock(Customer.class);
        Vehicle vehicle = mock(Vehicle.class);
        Lead lead = mock(Lead.class);
        lenient().when(dealership.getId()).thenReturn(DEALERSHIP_ID);
        lenient().when(customer.getFirstName()).thenReturn("Sam");
        lenient().when(customer.getLastName()).thenReturn("Taylor");
        lenient().when(vehicle.getModelYear()).thenReturn(2025);
        lenient().when(vehicle.getMake()).thenReturn("BMW");
        lenient().when(vehicle.getModel()).thenReturn("i4");
        lenient().when(lead.getId()).thenReturn(LEAD_ID);
        lenient().when(lead.getDealership()).thenReturn(dealership);
        lenient().when(lead.getCustomer()).thenReturn(customer);
        lenient().when(lead.getVehicle()).thenReturn(vehicle);
        lenient().when(lead.getStatus()).thenReturn(status);
        return lead;
    }
}
