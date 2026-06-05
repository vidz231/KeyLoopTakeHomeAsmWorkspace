package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadAssignmentPort;
import com.keyloop.leads.lead.domain.LeadAssignment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadAssignmentAdapter implements LeadAssignmentPort {

    private final LeadAssignmentRepository repository;

    public JpaLeadAssignmentAdapter(LeadAssignmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<LeadAssignment> findActiveByLeadIdForUpdate(UUID leadId) {
        return repository.findActiveByLeadIdForUpdate(leadId);
    }

    @Override
    public LeadAssignment save(LeadAssignment assignment) {
        return repository.save(assignment);
    }

    @Override
    public void flush() {
        repository.flush();
    }
}
