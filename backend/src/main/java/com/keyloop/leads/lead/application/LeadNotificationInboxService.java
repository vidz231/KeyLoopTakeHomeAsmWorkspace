package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.MarkAllNotificationsReadResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.NotificationListResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadNotificationInboxService {

    NotificationListResponse notifications(Authentication authentication, boolean unreadOnly, int page, int limit);

    LeadNotificationResponse markRead(Authentication authentication, UUID notificationId);

    MarkAllNotificationsReadResponse markAllRead(Authentication authentication);

    long deleteExpiredReadNotifications();

    long deleteExpiredReadNotifications(Instant now);
}
