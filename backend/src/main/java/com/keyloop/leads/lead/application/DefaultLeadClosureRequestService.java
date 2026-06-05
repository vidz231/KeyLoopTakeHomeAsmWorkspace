package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadClosureRequestResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReviewLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadClosureRequestPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadClosureDecision;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.shared.logging.CidLogContext;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultLeadClosureRequestService implements LeadClosureRequestService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLeadClosureRequestService.class);

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadPort leadPort;
    private final LeadClosureRequestPort leadClosureRequestPort;
    private final LeadActivityPort leadActivityPort;
    private final LeadFollowUpPort leadFollowUpPort;
    private final LeadResponseMapper mapper;
    private final LeadStatusNotificationService leadStatusNotificationService;
    private final LeadClosureRequestNotificationService leadClosureRequestNotificationService;
    private final LeadRealtimeService leadRealtimeService;

    public DefaultLeadClosureRequestService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        LeadPort leadPort,
        LeadClosureRequestPort leadClosureRequestPort,
        LeadActivityPort leadActivityPort,
        LeadFollowUpPort leadFollowUpPort,
        LeadResponseMapper mapper,
        LeadStatusNotificationService leadStatusNotificationService,
        LeadClosureRequestNotificationService leadClosureRequestNotificationService,
        LeadRealtimeService leadRealtimeService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadPort = leadPort;
        this.leadClosureRequestPort = leadClosureRequestPort;
        this.leadActivityPort = leadActivityPort;
        this.leadFollowUpPort = leadFollowUpPort;
        this.mapper = mapper;
        this.leadStatusNotificationService = leadStatusNotificationService;
        this.leadClosureRequestNotificationService = leadClosureRequestNotificationService;
        this.leadRealtimeService = leadRealtimeService;
    }

    @Override
    @Transactional
    public LeadClosureRequestResponse requestClosure(
        Authentication authentication,
        UUID leadId,
        CreateLeadClosureRequestCommand command
    ) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        Lead lead = lead(leadId);
        require(leadAccessPolicy.canRequestClosure(user, lead));
        LeadStatus requestedStatus = command.requestedStatus();
        if (!isClosedStatus(requestedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closure request status must be CLOSED_WON or CLOSED_LOST");
        }
        String reason = normalizeRequiredReason(command.reason());
        if (isClosedStatus(lead.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Lead is already closed");
        }
        if (leadClosureRequestPort.findPendingByLeadId(leadId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Lead already has a pending closure request");
        }

        LeadClosureRequest request = leadClosureRequestPort.save(new LeadClosureRequest(
            lead,
            user,
            requestedStatus,
            reason
        ));
        lead.touchLead();
        leadPort.save(lead);
        leadClosureRequestNotificationService.notifyClosureRequested(user, request);
        leadRealtimeService.publishClosureRequested(lead);

        log.info(
            "lead_closure_request_service event=request_closure lead_id={} closure_request_id={} requested_status={} actor_role={} request_id={}",
            lead.getId(),
            request.getId(),
            request.getRequestedStatus(),
            user.getRole(),
            CidLogContext.currentRequestId()
        );
        return mapper.closureRequest(request);
    }

    @Override
    @Transactional
    public LeadDetailResponse reviewClosureRequest(
        Authentication authentication,
        UUID leadId,
        UUID requestId,
        ReviewLeadClosureRequestCommand command
    ) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        Lead lead = lead(leadId);
        require(leadAccessPolicy.canReviewClosure(user, lead));
        LeadClosureRequest request = leadClosureRequestPort.findById(requestId)
            .filter(candidate -> candidate.getLead().getId().equals(leadId))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Closure request not found"));
        if (request.getStatus() != LeadClosureRequestStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Closure request is already reviewed");
        }

        String reviewerNote = normalizeBlank(command.reviewerNote());
        LeadStatus previousStatus = lead.getStatus();
        if (command.decision() == LeadClosureDecision.APPROVE) {
            request.approve(user, reviewerNote, Instant.now());
            if (previousStatus != request.getRequestedStatus()) {
                lead.updateStatus(request.getRequestedStatus());
                leadPort.save(lead);
                leadActivityPort.save(LeadActivity.statusChange(
                    lead,
                    user,
                    previousStatus,
                    request.getRequestedStatus(),
                    statusChangeReason(request, reviewerNote),
                    Instant.now()
                ));
                leadStatusNotificationService.notifyStatusChanged(user, lead, previousStatus);
                leadRealtimeService.publishStatusChanged(lead, previousStatus, request.getRequestedStatus());
            }
        } else {
            request.reject(user, reviewerNote, Instant.now());
            lead.touchLead();
            leadPort.save(lead);
        }

        leadClosureRequestPort.save(request);
        leadClosureRequestNotificationService.notifyClosureDecided(user, request);
        leadRealtimeService.publishClosureRequestDecided(lead);

        log.info(
            "lead_closure_request_service event=review_closure lead_id={} closure_request_id={} decision={} status={} request_id={}",
            lead.getId(),
            request.getId(),
            command.decision(),
            request.getStatus(),
            CidLogContext.currentRequestId()
        );
        return detail(lead);
    }

    private Lead lead(UUID leadId) {
        return leadPort.findById(leadId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found"));
    }

    private LeadDetailResponse detail(Lead lead) {
        return mapper.detail(
            lead,
            leadActivityPort.findTimelineByLeadId(lead.getId()),
            leadFollowUpPort.findByLeadIdForDetail(lead.getId()),
            leadClosureRequestPort.findPendingByLeadId(lead.getId()).orElse(null)
        );
    }

    private String normalizeRequiredReason(String reason) {
        String normalized = normalizeBlank(reason);
        if (normalized == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closure reason is required");
        }
        return normalized;
    }

    private String normalizeBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String statusChangeReason(LeadClosureRequest request, String reviewerNote) {
        if (reviewerNote == null) {
            return "Closure request approved: " + request.getReason();
        }
        return "Closure request approved: " + reviewerNote;
    }

    private boolean isClosedStatus(LeadStatus status) {
        return status == LeadStatus.CLOSED_WON || status == LeadStatus.CLOSED_LOST;
    }

    private void require(boolean allowed) {
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }
}
