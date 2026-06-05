package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadStatus;

public interface LeadStatusNotificationService {

    void notifyStatusChanged(AppUser actor, Lead lead, LeadStatus previousStatus);
}
