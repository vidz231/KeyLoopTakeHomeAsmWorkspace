package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangedEvent;
import com.keyloop.leads.lead.domain.UserRole;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public interface OnlineLeadEventPort {

    LeadEventSubscription subscribe(LeadEventSubscriber subscriber);

    void publish(LeadEventPublication publication);

    record LeadEventSubscriber(
        UUID subscriberId,
        UUID userId,
        UUID dealershipId,
        UserRole role,
        LeadEventSink sink
    ) {
    }

    record LeadEventPublication(
        UUID dealershipId,
        Set<UUID> salesUserIds,
        LeadChangedEvent event
    ) {
        public LeadEventPublication {
            salesUserIds = salesUserIds == null ? Set.of() : Set.copyOf(salesUserIds);
        }
    }

    @FunctionalInterface
    interface LeadEventSink {
        void send(LeadChangedEvent event) throws IOException;
    }

    @FunctionalInterface
    interface LeadEventSubscription {
        void close();
    }
}
