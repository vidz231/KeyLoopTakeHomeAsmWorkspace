package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadClosureDecidedPayload;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadClosureRequestedPayload;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadNotification;
import com.keyloop.leads.lead.domain.UserRole;
import com.keyloop.leads.lead.domain.Vehicle;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultLeadClosureRequestNotificationService implements LeadClosureRequestNotificationService {

    static final String CLOSURE_REQUESTED_TYPE = "LEAD_CLOSURE_REQUESTED";
    static final String CLOSURE_DECIDED_TYPE = "LEAD_CLOSURE_DECIDED";

    private final AppUserPort appUserPort;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadNotificationPort leadNotificationPort;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;
    private final LeadNotificationResponseMapper mapper;
    private final Clock clock;

    public DefaultLeadClosureRequestNotificationService(
        AppUserPort appUserPort,
        LeadAccessPolicy leadAccessPolicy,
        LeadNotificationPort leadNotificationPort,
        OnlineLeadNotificationPort onlineLeadNotificationPort,
        LeadNotificationResponseMapper mapper,
        Clock clock
    ) {
        this.appUserPort = appUserPort;
        this.leadAccessPolicy = leadAccessPolicy;
        this.leadNotificationPort = leadNotificationPort;
        this.onlineLeadNotificationPort = onlineLeadNotificationPort;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void notifyClosureRequested(AppUser actor, LeadClosureRequest request) {
        Lead lead = request.getLead();
        LeadClosureRequestedPayload payload = new LeadClosureRequestedPayload(
            request.getId(),
            customerDisplayName(lead),
            vehicleDisplayName(lead.getVehicle()),
            request.getRequestedStatus(),
            actor.getDisplayName(),
            request.getReason()
        );

        Instant createdAt = Instant.now(clock);
        List<LeadNotification> notifications = appUserPort.findActiveStaffByDealership(lead.getDealership().getId()).stream()
            .filter(user -> user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN)
            .filter(user -> !Objects.equals(user.getId(), actor.getId()))
            .filter(user -> leadAccessPolicy.canReadLead(user, lead))
            .map(user -> new LeadNotification(
                user,
                lead,
                actor,
                CLOSURE_REQUESTED_TYPE,
                payload.toMap(),
                createdAt
            ))
            .toList();

        leadNotificationPort.saveAll(notifications).forEach(notification ->
            onlineLeadNotificationPort.send(notification.getRecipient().getId(), mapper.response(notification))
        );
    }

    @Override
    @Transactional
    public void notifyClosureDecided(AppUser actor, LeadClosureRequest request) {
        Lead lead = request.getLead();
        LeadClosureDecidedPayload payload = new LeadClosureDecidedPayload(
            request.getId(),
            customerDisplayName(lead),
            vehicleDisplayName(lead.getVehicle()),
            request.getRequestedStatus(),
            decisionLabel(request.getStatus()),
            actor.getDisplayName(),
            request.getReviewerNote()
        );
        LeadNotification notification = new LeadNotification(
            request.getRequestedBy(),
            lead,
            actor,
            CLOSURE_DECIDED_TYPE,
            payload.toMap(),
            Instant.now(clock)
        );
        leadNotificationPort.saveAll(List.of(notification)).forEach(saved ->
            onlineLeadNotificationPort.send(saved.getRecipient().getId(), mapper.response(saved))
        );
    }

    private String decisionLabel(LeadClosureRequestStatus status) {
        return status == LeadClosureRequestStatus.APPROVED ? "APPROVED" : "REJECTED";
    }

    private String customerDisplayName(Lead lead) {
        return (lead.getCustomer().getFirstName() + " " + lead.getCustomer().getLastName()).trim();
    }

    private String vehicleDisplayName(Vehicle vehicle) {
        String makeModel = (vehicle.getMake() + " " + vehicle.getModel()).trim();
        if (vehicle.getModelYear() == null) {
            return makeModel;
        }
        return vehicle.getModelYear() + " " + makeModel;
    }
}
