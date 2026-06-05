package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.DashboardSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.PagedResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.UpdateLeadStatusCommand;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.util.UUID;
import org.springframework.security.core.Authentication;

public interface LeadService {

    PagedResponse<LeadSummaryResponse> listLeads(
        Authentication authentication,
        LeadStatus status,
        String sourceCode,
        UUID campaignId,
        UUID assignedUserId,
        boolean followUpDue,
        boolean closurePending,
        String search,
        int page,
        int limit
    );

    LeadDetailResponse leadDetail(Authentication authentication, UUID leadId);

    LeadDetailResponse createLead(Authentication authentication, CreateLeadCommand command);

    LeadDetailResponse updateStatus(Authentication authentication, UUID leadId, UpdateLeadStatusCommand command);

    DashboardSummaryResponse dashboardSummary(Authentication authentication);
}
