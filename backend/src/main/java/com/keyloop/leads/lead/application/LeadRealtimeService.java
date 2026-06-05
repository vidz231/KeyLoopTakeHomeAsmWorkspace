package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSink;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscription;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadRealtimeService {

    LeadEventSubscription subscribe(Authentication authentication, LeadEventSink sink);

    void publishLeadCreated(Lead lead);

    void publishStatusChanged(Lead lead, LeadStatus previousStatus, LeadStatus newStatus);

    void publishAssignmentChanged(Lead lead, UUID previousAssigneeId, UUID newAssigneeId);

    void publishActivityLogged(Lead lead);

    void publishClosureRequested(Lead lead);

    void publishClosureRequestDecided(Lead lead);
}
