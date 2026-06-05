package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort.LeadNotificationSink;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort.OnlineLeadNotificationSubscription;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadNotificationStreamService {

    LeadNotificationStreamSubscription subscribe(Authentication authentication, LeadNotificationSink sink);

    record LeadNotificationStreamSubscription(
        UUID userId,
        OnlineLeadNotificationSubscription subscription
    ) implements AutoCloseable {

        @Override
        public void close() {
            subscription.close();
        }
    }
}
