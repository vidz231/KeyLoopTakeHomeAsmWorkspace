package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.domain.LeadNotification;
import java.util.LinkedHashMap;
import org.springframework.stereotype.Component;

@Component
public class LeadNotificationResponseMapper {

    public LeadNotificationResponse response(LeadNotification notification) {
        return new LeadNotificationResponse(
            notification.getType(),
            notification.getId(),
            notification.getLead().getId(),
            notification.getActor().getId(),
            new LinkedHashMap<>(notification.getPayload()),
            notification.getCreatedAt(),
            notification.getReadAt(),
            notification.getExpiresAt()
        );
    }
}
