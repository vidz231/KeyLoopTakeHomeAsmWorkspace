package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.MarkAllNotificationsReadResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.NotificationListResponse;
import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.LeadNotification;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultLeadNotificationInboxService implements LeadNotificationInboxService {

    private static final Duration READ_RETENTION = Duration.ofDays(30);

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadNotificationPort leadNotificationPort;
    private final LeadNotificationResponseMapper mapper;
    private final Clock clock;

    public DefaultLeadNotificationInboxService(
        AuthenticatedUserService authenticatedUserService,
        LeadNotificationPort leadNotificationPort,
        LeadNotificationResponseMapper mapper,
        Clock clock
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadNotificationPort = leadNotificationPort;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationListResponse notifications(Authentication authentication, boolean unreadOnly, int page, int limit) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        Page<LeadNotification> notifications = leadNotificationPort.findByRecipient(
            user.getId(),
            unreadOnly,
            PageRequest.of(safePage, safeLimit, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return new NotificationListResponse(
            notifications.getContent().stream().map(mapper::response).toList(),
            safePage,
            safeLimit,
            notifications.getTotalElements(),
            notifications.getTotalPages(),
            notifications.hasNext(),
            leadNotificationPort.countUnread(user.getId())
        );
    }

    @Override
    @Transactional
    public LeadNotificationResponse markRead(Authentication authentication, UUID notificationId) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        LeadNotification notification = leadNotificationPort.findByIdAndRecipient(notificationId, user.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead(Instant.now(clock), READ_RETENTION);
        return mapper.response(leadNotificationPort.save(notification));
    }

    @Override
    @Transactional
    public MarkAllNotificationsReadResponse markAllRead(Authentication authentication) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        List<LeadNotification> unreadNotifications = leadNotificationPort.findUnreadByRecipient(user.getId());
        Instant readAt = Instant.now(clock);
        unreadNotifications.forEach(notification -> notification.markRead(readAt, READ_RETENTION));
        leadNotificationPort.saveAll(unreadNotifications);
        return new MarkAllNotificationsReadResponse(unreadNotifications.size(), leadNotificationPort.countUnread(user.getId()));
    }

    @Override
    @Transactional
    public long deleteExpiredReadNotifications() {
        return deleteExpiredReadNotifications(Instant.now(clock));
    }

    @Override
    @Transactional
    public long deleteExpiredReadNotifications(Instant now) {
        return leadNotificationPort.deleteExpired(now);
    }
}
