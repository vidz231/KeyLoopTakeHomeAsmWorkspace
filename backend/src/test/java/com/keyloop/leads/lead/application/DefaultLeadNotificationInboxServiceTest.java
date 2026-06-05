package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.MarkAllNotificationsReadResponse;
import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadNotification;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class DefaultLeadNotificationInboxServiceTest {

    private static final UUID RECIPIENT_ID = UUID.fromString("20000000-0000-0000-0000-000000000003");
    private static final UUID NOTIFICATION_ID = UUID.fromString("95000000-0000-0000-0000-000000000001");
    private static final Instant NOW = Instant.parse("2026-06-05T09:00:00Z");

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock LeadNotificationPort leadNotificationPort;

    @Test
    void shouldSetReadAtAndExpiresAtWhenNotificationIsMarkedRead() {
        AppUser recipient = user(RECIPIENT_ID);
        LeadNotification notification = notification(recipient);
        when(authenticatedUserService.currentUser(any())).thenReturn(recipient);
        when(leadNotificationPort.findByIdAndRecipient(NOTIFICATION_ID, RECIPIENT_ID)).thenReturn(Optional.of(notification));
        when(leadNotificationPort.save(notification)).thenReturn(notification);

        LeadNotificationResponse response = service().markRead(authentication(), NOTIFICATION_ID);

        assertThat(response.readAt()).isEqualTo(NOW);
        assertThat(response.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
        verify(leadNotificationPort).save(notification);
    }

    @Test
    void shouldMarkAllUnreadNotificationsReadWhenUserRequestsBulkRead() {
        AppUser recipient = user(RECIPIENT_ID);
        LeadNotification first = notification(recipient);
        LeadNotification second = notification(recipient);
        when(authenticatedUserService.currentUser(any())).thenReturn(recipient);
        when(leadNotificationPort.findUnreadByRecipient(RECIPIENT_ID)).thenReturn(List.of(first, second));
        when(leadNotificationPort.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(leadNotificationPort.countUnread(RECIPIENT_ID)).thenReturn(0L);

        MarkAllNotificationsReadResponse response = service().markAllRead(authentication());

        assertThat(response.markedRead()).isEqualTo(2);
        assertThat(response.unreadCount()).isZero();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<LeadNotification>> notificationsCaptor = ArgumentCaptor.forClass(List.class);
        verify(leadNotificationPort).saveAll(notificationsCaptor.capture());
        assertThat(notificationsCaptor.getValue()).allSatisfy(notification -> {
            assertThat(notification.getReadAt()).isEqualTo(NOW);
            assertThat(notification.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
        });
    }

    @Test
    void shouldDeleteReadNotificationsWhenRetentionWindowHasExpired() {
        Instant retentionCutoff = NOW.plus(Duration.ofDays(31));
        when(leadNotificationPort.deleteExpired(retentionCutoff)).thenReturn(2L);

        long deleted = service().deleteExpiredReadNotifications(retentionCutoff);

        assertThat(deleted).isEqualTo(2);
        verify(leadNotificationPort).deleteExpired(retentionCutoff);
    }

    private DefaultLeadNotificationInboxService service() {
        return new DefaultLeadNotificationInboxService(
            authenticatedUserService,
            leadNotificationPort,
            new LeadNotificationResponseMapper(),
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private UsernamePasswordAuthenticationToken authentication() {
        return new UsernamePasswordAuthenticationToken(RECIPIENT_ID.toString(), "local");
    }

    private AppUser user(UUID userId) {
        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(userId);
        return user;
    }

    private LeadNotification notification(AppUser recipient) {
        Lead lead = mock(Lead.class);
        AppUser actor = user(UUID.fromString("20000000-0000-0000-0000-000000000001"));
        lenient().when(lead.getId()).thenReturn(UUID.fromString("70000000-0000-0000-0000-000000000001"));
        return new LeadNotification(
            recipient,
            lead,
            actor,
            "LEAD_STATUS_CHANGED",
            Map.of(
                "customerDisplayName", "Sam Taylor",
                "vehicleDisplayName", "2025 BMW i4",
                "previousStatus", "NEW",
                "newStatus", "CONTACTED",
                "actorDisplayName", "Alice Sales"
            ),
            NOW
        );
    }
}
