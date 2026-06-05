package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public interface OnlineLeadNotificationPort {

    OnlineLeadNotificationSubscription subscribe(UUID userId, LeadNotificationSink sink);

    Set<UUID> onlineUserIds();

    void send(UUID userId, LeadNotificationResponse notification);

    @FunctionalInterface
    interface LeadNotificationSink {
        void send(LeadNotificationResponse notification) throws IOException;
    }

    interface OnlineLeadNotificationSubscription extends AutoCloseable {

        @Override
        void close();
    }
}
