package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.AssignLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadAssignmentResponse;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.LeadAssignmentPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.UserRole;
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
public class DefaultLeadAssignmentService implements LeadAssignmentService {

    private static final Logger log = LoggerFactory.getLogger(DefaultLeadAssignmentService.class);

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadPort leadPort;
    private final AppUserPort appUserPort;
    private final LeadAssignmentPort leadAssignmentPort;
    private final LeadResponseMapper mapper;
    private final LeadRealtimeService leadRealtimeService;

    public DefaultLeadAssignmentService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        LeadPort leadPort,
        AppUserPort appUserPort,
        LeadAssignmentPort leadAssignmentPort,
        LeadResponseMapper mapper,
        LeadRealtimeService leadRealtimeService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadPort = leadPort;
        this.appUserPort = appUserPort;
        this.leadAssignmentPort = leadAssignmentPort;
        this.mapper = mapper;
        this.leadRealtimeService = leadRealtimeService;
    }

    @Override
    @Transactional
    public LeadAssignmentResponse assignLead(Authentication authentication, UUID leadId, AssignLeadCommand command) {
        AppUser actor = authenticatedUserService.currentUser(authentication);
        Lead lead = leadPort.findById(leadId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lead not found"));
        if (!leadAccessPolicy.canAssignLead(actor, lead)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        AppUser assignee = appUserPort
            .findActiveByIdAndDealership(command.assignedToUserId(), actor.getDealership().getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assignee not found"));
        if (assignee.getRole() != UserRole.SALES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lead can only be assigned to a salesperson");
        }

        Instant now = Instant.now();
        LeadAssignment currentAssignment = leadAssignmentPort.findActiveByLeadIdForUpdate(leadId).orElse(null);
        UUID previousAssigneeId = currentAssignment == null ? null : currentAssignment.getAssignedTo().getId();
        LeadAssignment activeAssignment;
        if (currentAssignment != null && currentAssignment.getAssignedTo().getId().equals(assignee.getId())) {
            activeAssignment = currentAssignment;
        } else {
            if (currentAssignment != null) {
                currentAssignment.end(now);
                leadAssignmentPort.save(currentAssignment);
                leadAssignmentPort.flush();
            }
            activeAssignment = leadAssignmentPort.save(new LeadAssignment(lead, assignee, actor, now));
        }
        boolean assignmentAlreadyAttached = lead.getAssignments().stream()
            .anyMatch(assignment -> assignment.getId().equals(activeAssignment.getId()));
        if (!assignmentAlreadyAttached) {
            lead.getAssignments().add(activeAssignment);
        }
        lead.touchLead();
        leadPort.save(lead);

        log.info(
            "lead_assignment_service event=assign_lead lead_id={} assigned_to={} actor_role={} request_id={}",
            lead.getId(),
            activeAssignment.getAssignedTo().getId(),
            actor.getRole(),
            CidLogContext.currentRequestId()
        );
        if (!activeAssignment.getAssignedTo().getId().equals(previousAssigneeId)) {
            leadRealtimeService.publishAssignmentChanged(lead, previousAssigneeId, activeAssignment.getAssignedTo().getId());
        }
        return mapper.assignment(activeAssignment);
    }
}
