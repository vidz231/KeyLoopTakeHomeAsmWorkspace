package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReferenceDataResponse;
import org.springframework.security.core.Authentication;

public interface ReferenceDataService {

    CurrentUserResponse currentUser(Authentication authentication);

    ReferenceDataResponse referenceData(Authentication authentication);
}
