package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.AppUserOptionResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.CampaignResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.DealershipResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.EnumOptionResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSourceResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReferenceDataResponse;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.CampaignPort;
import com.keyloop.leads.lead.application.port.LeadSourcePort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Campaign;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadPriority;
import com.keyloop.leads.lead.domain.LeadSource;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultReferenceDataService implements ReferenceDataService {

    private final AuthenticatedUserService authenticatedUserService;
    private final AppUserPort appUserPort;
    private final LeadSourcePort leadSourcePort;
    private final CampaignPort campaignPort;

    public DefaultReferenceDataService(
        AuthenticatedUserService authenticatedUserService,
        AppUserPort appUserPort,
        LeadSourcePort leadSourcePort,
        CampaignPort campaignPort
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.appUserPort = appUserPort;
        this.leadSourcePort = leadSourcePort;
        this.campaignPort = campaignPort;
    }

    @Override
    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(Authentication authentication) {
        return currentUser(authenticatedUserService.currentUser(authentication));
    }

    @Override
    @Transactional(readOnly = true)
    public ReferenceDataResponse referenceData(Authentication authentication) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        UUID dealershipId = user.getDealership().getId();
        return new ReferenceDataResponse(
            currentUser(user),
            appUserPort.findActiveSalesByDealership(dealershipId).stream().map(this::userOption).toList(),
            leadSourcePort.findAllActive().stream().map(this::source).toList(),
            campaignPort.findByDealership(dealershipId).stream().map(this::campaign).toList(),
            enumOptions(LeadStatus.values()),
            enumOptions(LeadPriority.values()),
            enumOptions(LeadActivityType.values())
        );
    }

    private CurrentUserResponse currentUser(AppUser user) {
        return new CurrentUserResponse(
            user.getId(),
            user.getDisplayName(),
            user.getEmail(),
            user.getRole(),
            dealership(user.getDealership())
        );
    }

    private DealershipResponse dealership(Dealership dealership) {
        return new DealershipResponse(
            dealership.getId(),
            dealership.getCode(),
            dealership.getName(),
            dealership.getTimezone()
        );
    }

    private AppUserOptionResponse userOption(AppUser user) {
        return new AppUserOptionResponse(user.getId(), user.getDisplayName(), user.getEmail(), user.getRole());
    }

    private LeadSourceResponse source(LeadSource source) {
        return new LeadSourceResponse(source.getId(), source.getCode(), source.getName(), source.getChannel());
    }

    private CampaignResponse campaign(Campaign campaign) {
        return new CampaignResponse(
            campaign.getId(),
            campaign.getName(),
            campaign.getStatus(),
            campaign.getStartsAt(),
            campaign.getEndsAt()
        );
    }

    private <E extends Enum<E>> List<EnumOptionResponse> enumOptions(E[] values) {
        return Arrays.stream(values)
            .map(value -> new EnumOptionResponse(value.name(), label(value.name())))
            .toList();
    }

    private String label(String value) {
        String lower = value.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
