package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadStatusChangedPayload;
import com.keyloop.leads.lead.application.port.LeadNotificationPort;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadNotification;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.Vehicle;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultLeadStatusNotificationService implements LeadStatusNotificationService {

    private static final String STATUS_CHANGED_TYPE = "LEAD_STATUS_CHANGED";

    private final AppUserPort appUserPort;
    private final LeadAccessPolicy leadAccessPolicy;
    private final LeadNotificationPort leadNotificationPort;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;
    private final LeadNotificationResponseMapper mapper;
    private final Clock clock;

    public DefaultLeadStatusNotificationService(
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
    public void notifyStatusChanged(AppUser actor, Lead lead, LeadStatus previousStatus) {
        if (previousStatus == null || previousStatus == lead.getStatus()) {
            return;
        }

        LeadStatusChangedPayload payload = new LeadStatusChangedPayload(
            customerDisplayName(lead),
            vehicleDisplayName(lead.getVehicle()),
            previousStatus,
            lead.getStatus(),
            actor.getDisplayName()
        );

        Instant createdAt = Instant.now(clock);
        List<LeadNotification> notifications = appUserPort.findActiveStaffByDealership(lead.getDealership().getId()).stream()
            .filter(user -> !Objects.equals(user.getId(), actor.getId()))
            .filter(user -> leadAccessPolicy.canReadLead(user, lead))
            .map(user -> new LeadNotification(
                user,
                lead,
                actor,
                STATUS_CHANGED_TYPE,
                payload.toMap(),
                createdAt
            ))
            .toList();

        leadNotificationPort.saveAll(notifications).forEach(notification ->
            onlineLeadNotificationPort.send(notification.getRecipient().getId(), mapper.response(notification))
        );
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
