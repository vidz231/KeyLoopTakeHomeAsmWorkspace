package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.domain.LeadActivity;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadActivityAdapter implements LeadActivityPort {

    private final LeadActivityRepository repository;

    public JpaLeadActivityAdapter(LeadActivityRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<LeadActivity> findTimelineByLeadId(UUID leadId) {
        return repository.findByLeadIdOrderByOccurredAtAscCreatedAtAsc(leadId);
    }

    @Override
    public LeadActivity save(LeadActivity activity) {
        return repository.save(activity);
    }
}
