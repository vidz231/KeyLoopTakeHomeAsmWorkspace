package com.keyloop.leads.lead.application.contract;

import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.UUID;

public final class LeadRealtimeContracts {

    private LeadRealtimeContracts() {
    }

    public enum LeadChangeType {
        CREATED,
        STATUS_CHANGED,
        ASSIGNMENT_CHANGED,
        ACTIVITY_LOGGED,
        CLOSURE_REQUESTED,
        CLOSURE_REQUEST_DECIDED
    }

    public record LeadChangedEvent(
        UUID eventId,
        UUID leadId,
        LeadChangeType changeType,
        Instant changedAt,
        LeadStatus status
    ) {
    }
}
