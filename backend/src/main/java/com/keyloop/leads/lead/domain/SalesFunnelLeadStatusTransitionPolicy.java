package com.keyloop.leads.lead.domain;

import static com.keyloop.leads.lead.domain.LeadStatus.APPOINTMENT_SET;
import static com.keyloop.leads.lead.domain.LeadStatus.CLOSED_LOST;
import static com.keyloop.leads.lead.domain.LeadStatus.CLOSED_WON;
import static com.keyloop.leads.lead.domain.LeadStatus.CONTACTED;
import static com.keyloop.leads.lead.domain.LeadStatus.NEW;
import static com.keyloop.leads.lead.domain.LeadStatus.QUALIFIED;

import java.util.List;
import java.util.Map;

public final class SalesFunnelLeadStatusTransitionPolicy implements LeadStatusTransitionPolicy {

    private static final Map<LeadStatus, List<LeadStatus>> VALID_NEXT_STATUSES = Map.of(
        NEW, List.of(CONTACTED, CLOSED_LOST),
        CONTACTED, List.of(QUALIFIED, CLOSED_LOST),
        QUALIFIED, List.of(APPOINTMENT_SET, CLOSED_LOST),
        APPOINTMENT_SET, List.of(CLOSED_WON, CLOSED_LOST),
        CLOSED_WON, List.of(),
        CLOSED_LOST, List.of()
    );

    @Override
    public boolean canTransition(LeadStatus currentStatus, LeadStatus requestedStatus) {
        return validNextStatuses(currentStatus).contains(requestedStatus);
    }

    @Override
    public List<LeadStatus> validNextStatuses(LeadStatus currentStatus) {
        return VALID_NEXT_STATUSES.getOrDefault(currentStatus, List.of());
    }
}
