package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.api.LeadApiDtos.ApiEnvelope;
import com.keyloop.leads.lead.application.ReferenceDataService;
import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReferenceDataResponse;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    public ReferenceDataController(ReferenceDataService referenceDataService) {
        this.referenceDataService = referenceDataService;
    }

    @GetMapping("/me")
    public ApiEnvelope<CurrentUserResponse> me(Authentication authentication) {
        return ApiEnvelope.ok(referenceDataService.currentUser(authentication));
    }

    @GetMapping("/reference-data")
    public ApiEnvelope<ReferenceDataResponse> referenceData(Authentication authentication) {
        return ApiEnvelope.ok(referenceDataService.referenceData(authentication));
    }
}
