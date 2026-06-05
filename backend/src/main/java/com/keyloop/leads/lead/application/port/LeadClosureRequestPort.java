package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadClosureRequest;
import java.util.Optional;
import java.util.UUID;

public interface LeadClosureRequestPort {

    Optional<LeadClosureRequest> findById(UUID requestId);

    Optional<LeadClosureRequest> findPendingByLeadId(UUID leadId);

    LeadClosureRequest save(LeadClosureRequest request);
}
