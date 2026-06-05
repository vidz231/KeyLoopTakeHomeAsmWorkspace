package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadClosureRequestResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReviewLeadClosureRequestCommand;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadClosureRequestService {

    LeadClosureRequestResponse requestClosure(
        Authentication authentication,
        UUID leadId,
        CreateLeadClosureRequestCommand command
    );

    LeadDetailResponse reviewClosureRequest(
        Authentication authentication,
        UUID leadId,
        UUID requestId,
        ReviewLeadClosureRequestCommand command
    );
}
