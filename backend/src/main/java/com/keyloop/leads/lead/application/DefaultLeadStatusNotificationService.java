package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadStatusChangedNotification;
import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.Vehicle;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DefaultLeadStatusNotificationService implements LeadStatusNotificationService {

    private static final String STATUS_CHANGED_TYPE = "LEAD_STATUS_CHANGED";

    private final AppUserPort appUserPort;
    private final LeadAccessPolicy leadAccessPolicy;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;

    public DefaultLeadStatusNotificationService(
        AppUserPort appUserPort,
        LeadAccessPolicy leadAccessPolicy,
        OnlineLeadNotificationPort onlineLeadNotificationPort
    ) {
        this.appUserPort = appUserPort;
        this.leadAccessPolicy = leadAccessPolicy;
        this.onlineLeadNotificationPort = onlineLeadNotificationPort;
    }

    @Override
    public void notifyStatusChanged(AppUser actor, Lead lead, LeadStatus previousStatus) {
        if (previousStatus == null || previousStatus == lead.getStatus()) {
            return;
        }

        LeadStatusChangedNotification notification = new LeadStatusChangedNotification(
            STATUS_CHANGED_TYPE,
            UUID.randomUUID(),
            lead.getId(),
            customerDisplayName(lead),
            vehicleDisplayName(lead.getVehicle()),
            previousStatus,
            lead.getStatus(),
            actor.getId(),
            actor.getDisplayName(),
            Instant.now()
        );

        UUID dealershipId = lead.getDealership().getId();
        onlineLeadNotificationPort.onlineUserIds().stream()
            .filter(userId -> !Objects.equals(userId, actor.getId()))
            .map(userId -> appUserPort.findActiveByIdAndDealership(userId, dealershipId))
            .flatMap(optional -> optional.stream())
            .filter(user -> leadAccessPolicy.canReadLead(user, lead))
            .forEach(user -> onlineLeadNotificationPort.send(user.getId(), notification));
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
