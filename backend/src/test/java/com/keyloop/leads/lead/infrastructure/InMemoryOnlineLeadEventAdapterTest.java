package com.keyloop.leads.lead.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangedEvent;
import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangeType;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventPublication;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscriber;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryOnlineLeadEventAdapterTest {

    private final InMemoryOnlineLeadEventAdapter adapter = new InMemoryOnlineLeadEventAdapter();

    @Test
    void shouldRemoveSubscriberWhenSseSendFails() {
        UUID dealershipId = UUID.randomUUID();
        UUID salesUserId = UUID.randomUUID();
        AtomicInteger attempts = new AtomicInteger();
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            salesUserId,
            dealershipId,
            UserRole.SALES,
            event -> {
                attempts.incrementAndGet();
                throw new IOException("disconnected");
            }
        ));

        LeadEventPublication publication = publication(dealershipId, Set.of(salesUserId));
        adapter.publish(publication);
        adapter.publish(publication);

        assertThat(attempts).hasValue(1);
    }

    @Test
    void shouldDeliverEventsToManagersAndScopedSalespeople() {
        UUID dealershipId = UUID.randomUUID();
        UUID assignedSalesUserId = UUID.randomUUID();
        UUID unassignedSalesUserId = UUID.randomUUID();
        List<LeadChangedEvent> managerEvents = new ArrayList<>();
        List<LeadChangedEvent> assignedSalesEvents = new ArrayList<>();
        List<LeadChangedEvent> unassignedSalesEvents = new ArrayList<>();
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            UUID.randomUUID(),
            dealershipId,
            UserRole.MANAGER,
            managerEvents::add
        ));
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            assignedSalesUserId,
            dealershipId,
            UserRole.SALES,
            assignedSalesEvents::add
        ));
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            unassignedSalesUserId,
            dealershipId,
            UserRole.SALES,
            unassignedSalesEvents::add
        ));

        adapter.publish(publication(dealershipId, Set.of(assignedSalesUserId)));

        assertThat(managerEvents).hasSize(1);
        assertThat(assignedSalesEvents).hasSize(1);
        assertThat(unassignedSalesEvents).isEmpty();
    }

    private LeadEventPublication publication(UUID dealershipId, Set<UUID> salesUserIds) {
        return new LeadEventPublication(
            dealershipId,
            salesUserIds,
            new LeadChangedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                LeadChangeType.STATUS_CHANGED,
                Instant.parse("2026-05-29T09:00:00Z"),
                LeadStatus.CONTACTED
            )
        );
    }
}
