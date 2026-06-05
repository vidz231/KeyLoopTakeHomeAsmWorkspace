package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadStatusChangedNotification;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.springframework.stereotype.Component;

@Component
public class InMemoryOnlineLeadNotificationAdapter implements OnlineLeadNotificationPort {

    private final ConcurrentMap<UUID, CopyOnWriteArraySet<LeadNotificationSink>> sinksByUserId = new ConcurrentHashMap<>();

    @Override
    public OnlineLeadNotificationSubscription subscribe(UUID userId, LeadNotificationSink sink) {
        sinksByUserId.computeIfAbsent(userId, ignored -> new CopyOnWriteArraySet<>()).add(sink);
        return () -> unsubscribe(userId, sink);
    }

    @Override
    public Set<UUID> onlineUserIds() {
        return Set.copyOf(sinksByUserId.keySet());
    }

    @Override
    public void send(UUID userId, LeadStatusChangedNotification notification) {
        for (LeadNotificationSink sink : sinksByUserId.getOrDefault(userId, new CopyOnWriteArraySet<>())) {
            try {
                sink.send(notification);
            } catch (IOException | RuntimeException exception) {
                unsubscribe(userId, sink);
            }
        }
    }

    private void unsubscribe(UUID userId, LeadNotificationSink sink) {
        sinksByUserId.computeIfPresent(userId, (ignored, sinks) -> {
            sinks.remove(sink);
            return sinks.isEmpty() ? null : sinks;
        });
    }
}
