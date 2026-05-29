package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReferenceDataResponse;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.CampaignPort;
import com.keyloop.leads.lead.application.port.LeadSourcePort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Campaign;
import com.keyloop.leads.lead.domain.CampaignStatus;
import com.keyloop.leads.lead.domain.Dealership;
import com.keyloop.leads.lead.domain.LeadSource;
import com.keyloop.leads.lead.domain.LeadSourceChannel;
import com.keyloop.leads.lead.domain.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class DefaultReferenceDataServiceTest {

    @Mock AuthenticatedUserService authenticatedUserService;
    @Mock AppUserPort appUserPort;
    @Mock LeadSourcePort leadSourcePort;
    @Mock CampaignPort campaignPort;
    @InjectMocks DefaultReferenceDataService service;

    @Test
    void shouldReturnCurrentUserWhenAuthenticationIsValid() {
        AppUser manager = user(UserRole.MANAGER, "Mia Manager");
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);

        CurrentUserResponse response = service.currentUser(authentication(manager));

        assertThat(response.displayName()).isEqualTo("Mia Manager");
        assertThat(response.role()).isEqualTo(UserRole.MANAGER);
        assertThat(response.dealership().code()).isEqualTo("NORTH");
    }

    @Test
    void shouldReturnReferenceDataWhenUserBelongsToDealership() {
        AppUser manager = user(UserRole.MANAGER, "Mia Manager");
        AppUser salesperson = user(UserRole.SALES, "Alice Sales");
        LeadSource source = source();
        Campaign campaign = campaign();
        when(authenticatedUserService.currentUser(any())).thenReturn(manager);
        when(appUserPort.findActiveSalesByDealership(manager.getDealership().getId())).thenReturn(List.of(salesperson));
        when(leadSourcePort.findAllActive()).thenReturn(List.of(source));
        when(campaignPort.findByDealership(manager.getDealership().getId())).thenReturn(List.of(campaign));

        ReferenceDataResponse response = service.referenceData(authentication(manager));

        assertThat(response.salesUsers()).extracting("displayName").containsExactly("Alice Sales");
        assertThat(response.sources()).extracting("code").containsExactly("WEB");
        assertThat(response.campaigns()).extracting("name").containsExactly("Spring EV Test Drives");
        assertThat(response.statuses()).extracting("value").contains("NEW", "CONTACTED");
        assertThat(response.priorities()).extracting("value").contains("LOW", "NORMAL", "HIGH", "URGENT");
        assertThat(response.activityTypes()).extracting("value").contains("CALL", "EMAIL", "SMS", "NOTE", "MEETING");
    }

    private AppUser user(UserRole role, String displayName) {
        Dealership dealership = mock(Dealership.class);
        lenient().when(dealership.getId()).thenReturn(UUID.fromString("10000000-0000-0000-0000-000000000001"));
        lenient().when(dealership.getCode()).thenReturn("NORTH");
        lenient().when(dealership.getName()).thenReturn("North City Motors");
        lenient().when(dealership.getTimezone()).thenReturn("Europe/London");

        AppUser user = mock(AppUser.class);
        lenient().when(user.getId()).thenReturn(UUID.randomUUID());
        lenient().when(user.getDisplayName()).thenReturn(displayName);
        lenient().when(user.getEmail()).thenReturn(displayName.toLowerCase().replace(' ', '.') + "@example.com");
        lenient().when(user.getRole()).thenReturn(role);
        lenient().when(user.getDealership()).thenReturn(dealership);
        return user;
    }

    private LeadSource source() {
        LeadSource source = mock(LeadSource.class);
        when(source.getId()).thenReturn(UUID.fromString("30000000-0000-0000-0000-000000000001"));
        when(source.getCode()).thenReturn("WEB");
        when(source.getName()).thenReturn("Dealership Website");
        when(source.getChannel()).thenReturn(LeadSourceChannel.WEBSITE);
        return source;
    }

    private Campaign campaign() {
        Campaign campaign = mock(Campaign.class);
        when(campaign.getId()).thenReturn(UUID.fromString("60000000-0000-0000-0000-000000000001"));
        when(campaign.getName()).thenReturn("Spring EV Test Drives");
        when(campaign.getStatus()).thenReturn(CampaignStatus.ACTIVE);
        when(campaign.getStartsAt()).thenReturn(Instant.parse("2026-03-01T00:00:00Z"));
        when(campaign.getEndsAt()).thenReturn(Instant.parse("2026-06-30T23:59:59Z"));
        return campaign;
    }

    private UsernamePasswordAuthenticationToken authentication(AppUser user) {
        return new UsernamePasswordAuthenticationToken(user.getId().toString(), "local");
    }
}
