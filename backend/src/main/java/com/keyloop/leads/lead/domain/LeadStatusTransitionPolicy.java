package com.keyloop.leads.lead.domain;

import java.util.List;

public interface LeadStatusTransitionPolicy {

    boolean canTransition(LeadStatus currentStatus, LeadStatus requestedStatus);

    List<LeadStatus> validNextStatuses(LeadStatus currentStatus);
}
