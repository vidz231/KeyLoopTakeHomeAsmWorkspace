package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.application.port.LeadPort.LeadDashboardCounts;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadAdapter implements LeadPort {

    private final LeadRepository repository;

    public JpaLeadAdapter(LeadRepository repository) {
        this.repository = repository;
    }

    @Override
    public Page<Lead> searchInbox(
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
    ) {
        return repository.searchInbox(
            dealershipId,
            userId,
            assignedOnly,
            status,
            sourceCode,
            campaignId,
            assignedUserId,
            followUpDue,
            LeadFollowUpStatus.OPEN,
            closurePending,
            LeadClosureRequestStatus.PENDING,
            now,
            search,
            pageable
        );
    }

    @Override
    public Optional<Lead> findById(UUID leadId) {
        return repository.findById(leadId);
    }

    @Override
    public Lead save(Lead lead) {
        return repository.save(lead);
    }

    @Override
    public LeadDashboardCounts dashboardCounts(UUID dealershipId, UUID userId, boolean assignedOnly, Instant now) {
        return new LeadDashboardCounts(
            repository.countScopedInbox(dealershipId, userId, assignedOnly, null),
            repository.countScopedInbox(dealershipId, userId, assignedOnly, LeadStatus.NEW),
            repository.countScopedInbox(dealershipId, userId, assignedOnly, LeadStatus.CONTACTED),
            repository.countScopedUnassigned(dealershipId, userId, assignedOnly),
            repository.countScopedFollowUpsDue(dealershipId, userId, assignedOnly, LeadFollowUpStatus.OPEN, now),
            repository.countScopedClosureRequestsPending(
                dealershipId,
                userId,
                assignedOnly,
                LeadClosureRequestStatus.PENDING
            )
        );
    }
}
