package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadFollowUp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadFollowUpPort {

    Optional<LeadFollowUp> findById(UUID followUpId);

    Optional<LeadFollowUp> findNextOpenByLeadId(UUID leadId);

    List<LeadFollowUp> findByLeadIdForDetail(UUID leadId);

    LeadFollowUp save(LeadFollowUp followUp);
}
