package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadNotification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeadNotificationPort {

    List<LeadNotification> saveAll(List<LeadNotification> notifications);

    LeadNotification save(LeadNotification notification);

    Page<LeadNotification> findByRecipient(UUID recipientUserId, boolean unreadOnly, Pageable pageable);

    long countUnread(UUID recipientUserId);

    Optional<LeadNotification> findByIdAndRecipient(UUID notificationId, UUID recipientUserId);

    List<LeadNotification> findUnreadByRecipient(UUID recipientUserId);

    long deleteExpired(Instant now);
}
