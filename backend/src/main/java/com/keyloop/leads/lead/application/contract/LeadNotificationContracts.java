package com.keyloop.leads.lead.application.contract;

import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.UUID;

public final class LeadNotificationContracts {

    private LeadNotificationContracts() {
    }

    public record LeadStatusChangedNotification(
        String type,
        UUID notificationId,
        UUID leadId,
        String customerDisplayName,
        String vehicleDisplayName,
        LeadStatus previousStatus,
        LeadStatus newStatus,
        UUID actorUserId,
        String actorDisplayName,
        Instant changedAt
    ) {
    }
}
