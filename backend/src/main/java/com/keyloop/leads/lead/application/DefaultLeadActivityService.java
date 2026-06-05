package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadFollowUpPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadFollowUp;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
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
public class DefaultLeadActivityService implements LeadActivityService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLeadActivityService.class);

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadPort leadPort;
    private final LeadActivityPort leadActivityPort;
    private final LeadFollowUpPort leadFollowUpPort;
    private final LeadResponseMapper mapper;
    private final LeadRealtimeService leadRealtimeService;
    private final LeadStatusLifecyclePolicy leadStatusLifecyclePolicy;
    private final LeadStatusNotificationService leadStatusNotificationService;

    public DefaultLeadActivityService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        LeadPort leadPort,
        LeadActivityPort leadActivityPort,
        LeadFollowUpPort leadFollowUpPort,
        LeadResponseMapper mapper,
        LeadRealtimeService leadRealtimeService,
        LeadStatusLifecyclePolicy leadStatusLifecyclePolicy,
        LeadStatusNotificationService leadStatusNotificationService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadPort = leadPort;
        this.leadActivityPort = leadActivityPort;
        this.leadFollowUpPort = leadFollowUpPort;
        this.mapper = mapper;
        this.leadRealtimeService = leadRealtimeService;
        this.leadStatusLifecyclePolicy = leadStatusLifecyclePolicy;
        this.leadStatusNotificationService = leadStatusNotificationService;
    }

    @Override
    @Transactional
    public LeadActivityResponse logActivity(Authentication authentication, UUID leadId, CreateLeadActivityCommand command) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        Lead lead = leadPort.findById(leadId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found"));
        if (!leadAccessPolicy.canLogActivity(user, lead)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        LeadFollowUp completedFollowUp = command.completedFollowUpId() == null
            ? null
            : followUpForCompletion(command.completedFollowUpId(), lead);

        LeadStatus previousStatus = lead.getStatus();
        LeadActivity activity = leadActivityPort.save(new LeadActivity(
            lead,
            user,
            command.type(),
            command.summary(),
            command.notes(),
            command.occurredAt(),
            command.nextFollowUpAt()
        ));
        if (completedFollowUp != null) {
            completedFollowUp.complete(user, activity, activity.getOccurredAt());
            leadFollowUpPort.save(completedFollowUp);
        }
        if (command.nextFollowUpAt() != null) {
            leadFollowUpPort.save(new LeadFollowUp(lead, activity, command.nextFollowUpAt()));
        }
        LeadStatus nextStatus = leadStatusLifecyclePolicy.statusAfterActivity(previousStatus, activity.getType());
        if (nextStatus != previousStatus) {
            lead.updateStatus(nextStatus);
            leadActivityPort.save(LeadActivity.statusChange(
                lead,
                user,
                previousStatus,
                nextStatus,
                "Automatic status update after " + activity.getType() + " activity.",
                Instant.now()
            ));
            leadStatusNotificationService.notifyStatusChanged(user, lead, previousStatus);
            leadRealtimeService.publishStatusChanged(lead, previousStatus, nextStatus);
        } else {
            lead.touchLead();
        }
        leadPort.save(lead);

        log.info(
            "lead_activity_service event=log_activity lead_id={} activity_id={} type={} previous_status={} current_status={} actor_role={} request_id={}",
            lead.getId(),
            activity.getId(),
            activity.getType(),
            previousStatus,
            lead.getStatus(),
            user.getRole(),
            CidLogContext.currentRequestId()
        );
        leadRealtimeService.publishActivityLogged(lead);
        return mapper.activity(activity);
    }

    private LeadFollowUp followUpForCompletion(UUID followUpId, Lead lead) {
        LeadFollowUp followUp = leadFollowUpPort.findById(followUpId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Follow-up not found"));
        if (!followUp.getLead().getId().equals(lead.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Follow-up not found");
        }
        if (followUp.getStatus() != LeadFollowUpStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Follow-up already completed");
        }
        return followUp;
    }
}
