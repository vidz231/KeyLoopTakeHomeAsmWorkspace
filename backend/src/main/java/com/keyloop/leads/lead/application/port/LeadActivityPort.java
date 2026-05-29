package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadActivity;
import java.util.List;
import java.util.UUID;

public interface LeadActivityPort {

    List<LeadActivity> findTimelineByLeadId(UUID leadId);

    LeadActivity save(LeadActivity activity);
}
