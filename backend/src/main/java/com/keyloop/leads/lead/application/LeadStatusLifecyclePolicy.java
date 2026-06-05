package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadStatus;

public interface LeadStatusLifecyclePolicy {

    LeadStatus statusAfterActivity(LeadStatus currentStatus, LeadActivityType activityType);
}
