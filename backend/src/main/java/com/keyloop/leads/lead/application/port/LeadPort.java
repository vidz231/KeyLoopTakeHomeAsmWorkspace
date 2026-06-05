package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LeadPort {

    Page<Lead> searchInbox(
        UUID dealershipId,
        UUID userId,
        boolean assignedOnly,
        LeadStatus status,
        String sourceCode,
        UUID campaignId,
        UUID assignedUserId,
        boolean followUpDue,
        boolean closurePending,
        Instant now,
        String search,
        Pageable pageable
    );

    Optional<Lead> findById(UUID leadId);

    Lead save(Lead lead);

    LeadDashboardCounts dashboardCounts(UUID dealershipId, UUID userId, boolean assignedOnly, Instant now);

    record LeadDashboardCounts(
        long totalLeads,
        long newLeads,
        long contactedLeads,
        long unassignedLeads,
        long followUpsDue,
        long closureRequestsPending
    ) {
    }
}
