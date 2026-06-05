package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadClosureRequestPort;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadClosureRequestAdapter implements LeadClosureRequestPort {

    private final LeadClosureRequestRepository repository;

    public JpaLeadClosureRequestAdapter(LeadClosureRequestRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<LeadClosureRequest> findById(UUID requestId) {
        return repository.findById(requestId);
    }

    @Override
    public Optional<LeadClosureRequest> findPendingByLeadId(UUID leadId) {
        return repository.findFirstByLeadIdAndStatus(leadId, LeadClosureRequestStatus.PENDING);
    }

    @Override
    public LeadClosureRequest save(LeadClosureRequest request) {
        return repository.save(request);
    }
}
