package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadAssignment;
import java.util.Optional;
import java.util.UUID;

public interface LeadAssignmentPort {

    Optional<LeadAssignment> findActiveByLeadIdForUpdate(UUID leadId);

    LeadAssignment save(LeadAssignment assignment);

    void flush();
}
