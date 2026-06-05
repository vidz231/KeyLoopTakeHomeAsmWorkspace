package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadNotification;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadNotificationRepository extends JpaRepository<LeadNotification, UUID> {

    @Query("""
        select notification
        from LeadNotification notification
        where notification.recipient.id = :recipientUserId
          and (:unreadOnly = false or notification.readAt is null)
        """)
    Page<LeadNotification> findByRecipient(
        @Param("recipientUserId") UUID recipientUserId,
        @Param("unreadOnly") boolean unreadOnly,
        Pageable pageable
    );

    long countByRecipientIdAndReadAtIsNull(UUID recipientUserId);

    Optional<LeadNotification> findByIdAndRecipientId(UUID notificationId, UUID recipientUserId);

    List<LeadNotification> findByRecipientIdAndReadAtIsNullOrderByCreatedAtDesc(UUID recipientUserId);

    @Modifying
    @Query("""
        delete from LeadNotification notification
        where notification.expiresAt is not null
          and notification.expiresAt <= :now
        """)
    long deleteExpired(@Param("now") Instant now);
}
