package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.domain.LeadNotification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadNotificationAdapter implements LeadNotificationPort {

    private final LeadNotificationRepository repository;

    public JpaLeadNotificationAdapter(LeadNotificationRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<LeadNotification> saveAll(List<LeadNotification> notifications) {
        return repository.saveAll(notifications);
    }

    @Override
    public LeadNotification save(LeadNotification notification) {
        return repository.save(notification);
    }

    @Override
    public Page<LeadNotification> findByRecipient(UUID recipientUserId, boolean unreadOnly, Pageable pageable) {
        return repository.findByRecipient(recipientUserId, unreadOnly, pageable);
    }

    @Override
    public long countUnread(UUID recipientUserId) {
        return repository.countByRecipientIdAndReadAtIsNull(recipientUserId);
    }

    @Override
    public Optional<LeadNotification> findByIdAndRecipient(UUID notificationId, UUID recipientUserId) {
        return repository.findByIdAndRecipientId(notificationId, recipientUserId);
    }

    @Override
    public List<LeadNotification> findUnreadByRecipient(UUID recipientUserId) {
        return repository.findByRecipientIdAndReadAtIsNullOrderByCreatedAtDesc(recipientUserId);
    }

    @Override
    public long deleteExpired(Instant now) {
        return repository.deleteExpired(now);
    }
}
