package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.DashboardSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.PagedResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.UpdateLeadStatusCommand;
import com.keyloop.leads.lead.application.port.CampaignPort;
import com.keyloop.leads.lead.application.port.CustomerPort;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadClosureRequestPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.application.port.LeadPort.LeadDashboardCounts;
import com.keyloop.leads.lead.application.port.LeadSourcePort;
import com.keyloop.leads.lead.application.port.VehiclePort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Campaign;
import com.keyloop.leads.lead.domain.Customer;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadFollowUp;
import com.keyloop.leads.lead.domain.LeadPriority;
import com.keyloop.leads.lead.domain.LeadSource;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.lead.domain.Vehicle;
import com.keyloop.leads.shared.logging.CidLogContext;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultLeadService implements LeadService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLeadService.class);

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadPort leadPort;
    private final CustomerPort customerPort;
    private final VehiclePort vehiclePort;
    private final LeadSourcePort leadSourcePort;
    private final CampaignPort campaignPort;
    private final LeadActivityPort leadActivityPort;
    private final LeadFollowUpPort leadFollowUpPort;
    private final LeadClosureRequestPort leadClosureRequestPort;
    private final LeadResponseMapper mapper;
    private final LeadStatusNotificationService leadStatusNotificationService;
    private final LeadClosureRequestNotificationService leadClosureRequestNotificationService;
    private final LeadRealtimeService leadRealtimeService;

    public DefaultLeadService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        LeadPort leadPort,
        CustomerPort customerPort,
        VehiclePort vehiclePort,
        LeadSourcePort leadSourcePort,
        CampaignPort campaignPort,
        LeadActivityPort leadActivityPort,
        LeadFollowUpPort leadFollowUpPort,
        LeadClosureRequestPort leadClosureRequestPort,
        LeadResponseMapper mapper,
        LeadStatusNotificationService leadStatusNotificationService,
        LeadClosureRequestNotificationService leadClosureRequestNotificationService,
        LeadRealtimeService leadRealtimeService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadPort = leadPort;
        this.customerPort = customerPort;
        this.vehiclePort = vehiclePort;
        this.leadSourcePort = leadSourcePort;
        this.campaignPort = campaignPort;
        this.leadActivityPort = leadActivityPort;
        this.leadFollowUpPort = leadFollowUpPort;
        this.leadClosureRequestPort = leadClosureRequestPort;
        this.mapper = mapper;
        this.leadStatusNotificationService = leadStatusNotificationService;
        this.leadClosureRequestNotificationService = leadClosureRequestNotificationService;
        this.leadRealtimeService = leadRealtimeService;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<LeadSummaryResponse> listLeads(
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
    ) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        require(leadAccessPolicy.canReadInbox(user));

        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        boolean assignedOnly = user.getRole() == UserRole.SALES;
        Instant now = Instant.now();
        Page<Lead> result = leadPort.searchInbox(
            user.getDealership().getId(),
            user.getId(),
            assignedOnly,
            status,
            normalizeSourceCode(sourceCode),
            campaignId,
            assignedUserId,
            followUpDue,
            closurePending,
            now,
            normalizeSearch(search),
            PageRequest.of(safePage, safeLimit, Sort.by(Sort.Direction.DESC, "receivedAt"))
        );

        log.info(
            "lead_service event=list_leads result_count={} total_items={} user_role={} request_id={}",
            result.getNumberOfElements(),
            result.getTotalElements(),
            user.getRole(),
            CidLogContext.currentRequestId()
        );
        return new PagedResponse<>(
            result.getContent().stream().map(this::summary).toList(),
            safePage,
            safeLimit,
            result.getTotalElements(),
            result.getTotalPages(),
            result.hasNext()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public LeadDetailResponse leadDetail(Authentication authentication, UUID leadId) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        Lead lead = lead(leadId);
        require(leadAccessPolicy.canReadLead(user, lead));
        return mapper.detail(
            lead,
            leadActivityPort.findTimelineByLeadId(leadId),
            leadFollowUpPort.findByLeadIdForDetail(leadId),
            leadClosureRequestPort.findPendingByLeadId(leadId).orElse(null)
        );
    }

    @Override
    @Transactional
    public LeadDetailResponse createLead(Authentication authentication, CreateLeadCommand command) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        require(leadAccessPolicy.canCreateLead(user));

        LeadSource source = leadSourcePort.findActiveByCode(normalizeSourceCode(command.sourceCode()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown lead source"));
        Campaign campaign = command.campaignId() == null ? null : campaignPort
            .findByIdAndDealership(command.campaignId(), user.getDealership().getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown campaign"));

        Customer customer = customer(command, user);
        Vehicle vehicle = vehicle(command, user);
        Lead lead = leadPort.save(new Lead(
            user.getDealership(),
            customer,
            vehicle,
            source,
            campaign,
            command.priority() == null ? LeadPriority.NORMAL : command.priority(),
            command.inquiryMessage(),
            command.receivedAt()
        ));

        log.info(
            "lead_service event=create_lead lead_id={} dealership_id={} source_code={} request_id={}",
            lead.getId(),
            lead.getDealership().getId(),
            lead.getSource().getCode(),
            CidLogContext.currentRequestId()
        );
        leadRealtimeService.publishLeadCreated(lead);
        return mapper.detail(
            lead,
            leadActivityPort.findTimelineByLeadId(lead.getId()),
            leadFollowUpPort.findByLeadIdForDetail(lead.getId()),
            null
        );
    }

    @Override
    @Transactional
    public LeadDetailResponse updateStatus(Authentication authentication, UUID leadId, UpdateLeadStatusCommand command) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        Lead lead = lead(leadId);
        require(leadAccessPolicy.canUpdateStatus(user, lead));
        LeadStatus previousStatus = lead.getStatus();
        if (previousStatus == command.status()) {
            log.info(
                "lead_service event=update_status_noop lead_id={} status={} request_id={}",
                lead.getId(),
                lead.getStatus(),
                CidLogContext.currentRequestId()
            );
            return mapper.detail(
                lead,
                leadActivityPort.findTimelineByLeadId(leadId),
                leadFollowUpPort.findByLeadIdForDetail(leadId),
                leadClosureRequestPort.findPendingByLeadId(leadId).orElse(null)
            );
        }
        lead.updateStatus(command.status());
        resolvePendingClosureRequestAfterManualClose(user, lead, command.status());
        leadPort.save(lead);
        leadActivityPort.save(LeadActivity.statusChange(
            lead,
            user,
            previousStatus,
            command.status(),
            normalizeBlank(command.reason()),
            Instant.now()
        ));
        leadStatusNotificationService.notifyStatusChanged(user, lead, previousStatus);

        log.info(
            "lead_service event=update_status lead_id={} status={} request_id={}",
            lead.getId(),
            lead.getStatus(),
            CidLogContext.currentRequestId()
        );
        leadRealtimeService.publishStatusChanged(lead, previousStatus, command.status());
        return mapper.detail(
            lead,
            leadActivityPort.findTimelineByLeadId(leadId),
            leadFollowUpPort.findByLeadIdForDetail(leadId),
            leadClosureRequestPort.findPendingByLeadId(leadId).orElse(null)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse dashboardSummary(Authentication authentication) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        require(leadAccessPolicy.canReadInbox(user));
        boolean assignedOnly = user.getRole() == UserRole.SALES;
        LeadDashboardCounts counts = leadPort.dashboardCounts(
            user.getDealership().getId(),
            user.getId(),
            assignedOnly,
            Instant.now()
        );
        return new DashboardSummaryResponse(
            counts.totalLeads(),
            counts.newLeads(),
            counts.contactedLeads(),
            counts.unassignedLeads(),
            counts.followUpsDue(),
            counts.closureRequestsPending()
        );
    }

    private Customer customer(CreateLeadCommand command, AppUser user) {
        String email = normalizeBlank(command.customer().email());
        if (email != null) {
            return customerPort.findByDealershipAndEmail(user.getDealership().getId(), email)
                .orElseGet(() -> customerPort.save(new Customer(
                    user.getDealership(),
                    command.customer().firstName(),
                    command.customer().lastName(),
                    email,
                    command.customer().phone()
                )));
        }
        return customerPort.save(new Customer(
            user.getDealership(),
            command.customer().firstName(),
            command.customer().lastName(),
            null,
            command.customer().phone()
        ));
    }

    private Vehicle vehicle(CreateLeadCommand command, AppUser user) {
        String vin = normalizeBlank(command.vehicle().vin());
        if (vin != null) {
            return vehiclePort.findByDealershipAndVin(user.getDealership().getId(), vin)
                .orElseGet(() -> vehiclePort.save(new Vehicle(
                    user.getDealership(),
                    vin,
                    command.vehicle().make(),
                    command.vehicle().model(),
                    command.vehicle().modelYear(),
                    command.vehicle().registrationNumber()
                )));
        }
        return vehiclePort.save(new Vehicle(
            user.getDealership(),
            null,
            command.vehicle().make(),
            command.vehicle().model(),
            command.vehicle().modelYear(),
            command.vehicle().registrationNumber()
        ));
    }

    private Lead lead(UUID leadId) {
        return leadPort.findById(leadId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found"));
    }

    private LeadSummaryResponse summary(Lead lead) {
        List<LeadActivity> timeline = leadActivityPort.findTimelineByLeadId(lead.getId());
        LeadActivity lastActivity = timeline.isEmpty() ? null : timeline.get(timeline.size() - 1);
        LeadFollowUp nextOpenFollowUp = leadFollowUpPort.findNextOpenByLeadId(lead.getId()).orElse(null);
        LeadClosureRequest pendingClosureRequest = leadClosureRequestPort.findPendingByLeadId(lead.getId()).orElse(null);
        return mapper.summary(lead, lastActivity, nextOpenFollowUp, pendingClosureRequest);
    }

    private void resolvePendingClosureRequestAfterManualClose(AppUser user, Lead lead, LeadStatus requestedStatus) {
        if (!isClosedStatus(requestedStatus)) {
            return;
        }
        leadClosureRequestPort.findPendingByLeadId(lead.getId()).ifPresent(request -> {
            if (request.getRequestedStatus() == requestedStatus) {
                request.approve(user, "Resolved by manual status update.", Instant.now());
            } else {
                request.reject(user, "Resolved by manual status update to " + requestedStatus + ".", Instant.now());
            }
            leadClosureRequestPort.save(request);
            leadClosureRequestNotificationService.notifyClosureDecided(user, request);
        });
    }

    private boolean isClosedStatus(LeadStatus status) {
        return status == LeadStatus.CLOSED_WON || status == LeadStatus.CLOSED_LOST;
    }

    private void require(boolean allowed) {
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private String normalizeSourceCode(String sourceCode) {
        return normalizeBlank(sourceCode) == null ? null : sourceCode.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeSearch(String search) {
        String normalized = normalizeBlank(search);
        return normalized == null ? "" : normalized;
    }

    private String normalizeBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
