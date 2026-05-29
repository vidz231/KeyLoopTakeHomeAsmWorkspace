package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.AssignLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadAssignmentResponse;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadAssignmentService {

    LeadAssignmentResponse assignLead(Authentication authentication, UUID leadId, AssignLeadCommand command);
}
