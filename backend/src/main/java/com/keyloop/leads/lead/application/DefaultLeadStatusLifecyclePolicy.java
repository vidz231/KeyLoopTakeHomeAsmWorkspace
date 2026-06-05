package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class DefaultLeadStatusLifecyclePolicy implements LeadStatusLifecyclePolicy {

    private static final Set<LeadActivityType> CUSTOMER_CONTACT_ACTIVITIES = EnumSet.of(
        LeadActivityType.CALL,
        LeadActivityType.EMAIL,
        LeadActivityType.SMS,
        LeadActivityType.MEETING
    );

    @Override
    public LeadStatus statusAfterActivity(LeadStatus currentStatus, LeadActivityType activityType) {
        if (currentStatus == LeadStatus.NEW && CUSTOMER_CONTACT_ACTIVITIES.contains(activityType)) {
            return LeadStatus.CONTACTED;
        }
        return currentStatus;
    }
}
