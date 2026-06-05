package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.domain.LeadFollowUp;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadFollowUpAdapter implements LeadFollowUpPort {

    private final LeadFollowUpRepository repository;

    public JpaLeadFollowUpAdapter(LeadFollowUpRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<LeadFollowUp> findById(UUID followUpId) {
        return repository.findById(followUpId);
    }

    @Override
    public Optional<LeadFollowUp> findNextOpenByLeadId(UUID leadId) {
        return repository.findFirstByLeadIdAndStatusOrderByDueAtAscCreatedAtAsc(
            leadId,
            LeadFollowUpStatus.OPEN
        );
    }

    @Override
    public List<LeadFollowUp> findByLeadIdForDetail(UUID leadId) {
        return repository.findByLeadIdForDetail(leadId);
    }

    @Override
    public LeadFollowUp save(LeadFollowUp followUp) {
        return repository.save(followUp);
    }
}
