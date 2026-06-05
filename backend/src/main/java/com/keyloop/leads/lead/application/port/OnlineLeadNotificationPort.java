package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadStatusChangedNotification;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;

public interface OnlineLeadNotificationPort {

    OnlineLeadNotificationSubscription subscribe(UUID userId, LeadNotificationSink sink);

    Set<UUID> onlineUserIds();

    void send(UUID userId, LeadStatusChangedNotification notification);

    @FunctionalInterface
    interface LeadNotificationSink {
        void send(LeadStatusChangedNotification notification) throws IOException;
    }

    interface OnlineLeadNotificationSubscription extends AutoCloseable {

        @Override
        void close();
    }
}
