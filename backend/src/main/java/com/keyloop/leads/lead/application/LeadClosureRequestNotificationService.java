package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.LeadClosureRequest;

public interface LeadClosureRequestNotificationService {

    void notifyClosureRequested(AppUser actor, LeadClosureRequest request);

    void notifyClosureDecided(AppUser actor, LeadClosureRequest request);
}
