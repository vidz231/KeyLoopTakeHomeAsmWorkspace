package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.OnlineLeadEventPort;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Component;

@Component
public class InMemoryOnlineLeadEventAdapter implements OnlineLeadEventPort {

    private final ConcurrentMap<UUID, LeadEventSubscriber> subscribers = new ConcurrentHashMap<>();

    @Override
    public LeadEventSubscription subscribe(LeadEventSubscriber subscriber) {
        subscribers.put(subscriber.subscriberId(), subscriber);
        return () -> subscribers.remove(subscriber.subscriberId());
    }

    @Override
    public void publish(LeadEventPublication publication) {
        subscribers.values().forEach(subscriber -> {
            if (!shouldReceive(subscriber, publication)) {
                return;
            }
            try {
                subscriber.sink().send(publication.event());
            } catch (Exception exception) {
                subscribers.remove(subscriber.subscriberId());
            }
        });
    }

    private boolean shouldReceive(LeadEventSubscriber subscriber, LeadEventPublication publication) {
        if (!subscriber.dealershipId().equals(publication.dealershipId())) {
            return false;
        }
        if (subscriber.role() == UserRole.MANAGER || subscriber.role() == UserRole.ADMIN) {
            return true;
        }
        return subscriber.role() == UserRole.SALES && publication.salesUserIds().contains(subscriber.userId());
    }
}
