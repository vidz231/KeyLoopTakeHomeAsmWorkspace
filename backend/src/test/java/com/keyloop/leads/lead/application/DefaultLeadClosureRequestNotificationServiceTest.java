package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Customer;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadNotification;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.lead.domain.Vehicle;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultLeadClosureRequestNotificationServiceTest {

    private static final UUID DEALERSHIP_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID SALES_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID MANAGER_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");
    private static final UUID ADMIN_ID = UUID.fromString("20000000-0000-0000-0000-000000000004");
    private static final Instant NOW = Instant.parse("2026-06-05T09:00:00Z");

    @Mock AppUserPort appUserPort;
    @Mock LeadAccessPolicy leadAccessPolicy;
    @Mock LeadNotificationPort leadNotificationPort;
    @Mock OnlineLeadNotificationPort onlineLeadNotificationPort;

    @Test
    void shouldNotifyManagersWhenClosureRequested() {
        AppUser salesperson = user(SALES_ID, UserRole.SALES, "Alice Sales");
        AppUser manager = user(MANAGER_ID, UserRole.MANAGER, "Mia Manager");
        AppUser admin = user(ADMIN_ID, UserRole.ADMIN, "Andy Admin");
        Lead lead = lead();
        LeadClosureRequest request = new LeadClosureRequest(
            lead,
            salesperson,
            LeadStatus.CLOSED_LOST,
            "Customer bought elsewhere"
        );
        when(appUserPort.findActiveStaffByDealership(DEALERSHIP_ID)).thenReturn(List.of(salesperson, manager, admin));
        when(leadAccessPolicy.canReadLead(manager, lead)).thenReturn(true);
        when(leadAccessPolicy.canReadLead(admin, lead)).thenReturn(true);
        when(leadNotificationPort.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service().notifyClosureRequested(salesperson, request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LeadNotification>> notificationCaptor = ArgumentCaptor.forClass(List.class);
        verify(leadNotificationPort).saveAll(notificationCaptor.capture());
        assertThat(notificationCaptor.getValue())
            .hasSize(2)
            .extracting(notification -> notification.getRecipient().getId())
            .containsExactly(MANAGER_ID, ADMIN_ID);
        assertThat(notificationCaptor.getValue()).allSatisfy(notification -> {
            assertThat(notification.getType()).isEqualTo("LEAD_CLOSURE_REQUESTED");
            assertThat(notification.getCreatedAt()).isEqualTo(NOW);
            assertThat(notification.getPayload())
                .containsEntry("customerDisplayName", "Sam Taylor")
                .containsEntry("vehicleDisplayName", "2025 BMW i4")
                .containsEntry("requestedStatus", "CLOSED_LOST")
                .containsEntry("requesterDisplayName", "Alice Sales")
                .containsEntry("reason", "Customer bought elsewhere");
        });
        verify(onlineLeadNotificationPort).send(eq(MANAGER_ID), any());
        verify(onlineLeadNotificationPort).send(eq(ADMIN_ID), any());
        verify(onlineLeadNotificationPort, never()).send(eq(SALES_ID), any());
    }

    @Test
    void shouldNotifyRequesterWhenClosureDecided() {
        AppUser salesperson = user(SALES_ID, UserRole.SALES, "Alice Sales");
        AppUser manager = user(MANAGER_ID, UserRole.MANAGER, "Mia Manager");
        Lead lead = lead();
        LeadClosureRequest request = new LeadClosureRequest(
            lead,
            salesperson,
            LeadStatus.CLOSED_WON,
            "Customer signed purchase agreement"
        );
        request.approve(manager, "Reviewed signed order", NOW);
        when(leadNotificationPort.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service().notifyClosureDecided(manager, request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LeadNotification>> notificationCaptor = ArgumentCaptor.forClass(List.class);
        verify(leadNotificationPort).saveAll(notificationCaptor.capture());
        assertThat(notificationCaptor.getValue()).singleElement().satisfies(notification -> {
            assertThat(notification.getRecipient().getId()).isEqualTo(SALES_ID);
            assertThat(notification.getActor().getId()).isEqualTo(MANAGER_ID);
            assertThat(notification.getType()).isEqualTo("LEAD_CLOSURE_DECIDED");
            assertThat(notification.getPayload())
                .containsEntry("requestedStatus", "CLOSED_WON")
                .containsEntry("decision", "APPROVED")
                .containsEntry("reviewerDisplayName", "Mia Manager")
                .containsEntry("reviewerNote", "Reviewed signed order");
        });
        verify(onlineLeadNotificationPort).send(eq(SALES_ID), any());
    }

    private DefaultLeadClosureRequestNotificationService service() {
        return new DefaultLeadClosureRequestNotificationService(
            appUserPort,
            leadAccessPolicy,
            leadNotificationPort,
            onlineLeadNotificationPort,
            new LeadNotificationResponseMapper(),
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private AppUser user(UUID userId, UserRole role, String displayName) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(DEALERSHIP_ID);
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDisplayName()).thenReturn(displayName);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private Lead lead() {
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
        lenient().when(lead.getId()).thenReturn(UUID.fromString("70000000-0000-0000-0000-000000000001"));
        lenient().when(lead.getDealership()).thenReturn(dealership);
        lenient().when(lead.getCustomer()).thenReturn(customer);
        lenient().when(lead.getVehicle()).thenReturn(vehicle);
        return lead;
    }
}
