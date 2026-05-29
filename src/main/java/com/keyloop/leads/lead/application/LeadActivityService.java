package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadActivityService {

    LeadActivityResponse logActivity(Authentication authentication, UUID leadId, CreateLeadActivityCommand command);
}
