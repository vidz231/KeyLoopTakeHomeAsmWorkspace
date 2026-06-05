package com.keyloop.leads.lead.application.contract;

import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LeadNotificationContracts {

    private LeadNotificationContracts() {
    }

    public record LeadNotificationResponse(
        String type,
        UUID notificationId,
        UUID leadId,
        UUID actorUserId,
        Map<String, Object> payload,
        Instant createdAt,
        Instant readAt,
        Instant expiresAt
    ) {
    }

    public record LeadStatusChangedPayload(
        String customerDisplayName,
        String vehicleDisplayName,
        LeadStatus previousStatus,
        LeadStatus newStatus,
        String actorDisplayName
    ) {
        public Map<String, Object> toMap() {
            return Map.of(
                "customerDisplayName", customerDisplayName,
                "vehicleDisplayName", vehicleDisplayName,
                "previousStatus", previousStatus.name(),
                "newStatus", newStatus.name(),
                "actorDisplayName", actorDisplayName
            );
        }
    }

    public record NotificationListResponse(
        List<LeadNotificationResponse> items,
        int page,
        int limit,
        long totalItems,
        int totalPages,
        boolean hasMore,
        long unreadCount
    ) {
    }

    public record MarkAllNotificationsReadResponse(
        int markedRead,
        long unreadCount
    ) {
    }
}
