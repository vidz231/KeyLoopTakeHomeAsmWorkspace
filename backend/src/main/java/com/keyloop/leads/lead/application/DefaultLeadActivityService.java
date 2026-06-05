package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.application.port.LeadActivityPort;
import com.keyloop.leads.lead.application.port.LeadPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.shared.logging.CidLogContext;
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
    private final LeadResponseMapper mapper;
    private final LeadRealtimeService leadRealtimeService;

    public DefaultLeadActivityService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        LeadPort leadPort,
        LeadActivityPort leadActivityPort,
        LeadResponseMapper mapper,
        LeadRealtimeService leadRealtimeService
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadPort = leadPort;
        this.leadActivityPort = leadActivityPort;
        this.mapper = mapper;
        this.leadRealtimeService = leadRealtimeService;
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

        LeadActivity activity = leadActivityPort.save(new LeadActivity(
            lead,
            user,
            command.type(),
            command.summary(),
            command.notes(),
            command.occurredAt(),
            command.nextFollowUpAt()
        ));
        lead.touchLead();
        leadPort.save(lead);

        log.info(
            "lead_activity_service event=log_activity lead_id={} activity_id={} type={} actor_role={} request_id={}",
            lead.getId(),
            activity.getId(),
            activity.getType(),
            user.getRole(),
            CidLogContext.currentRequestId()
        );
        leadRealtimeService.publishActivityLogged(lead);
        return mapper.activity(activity);
    }
}
