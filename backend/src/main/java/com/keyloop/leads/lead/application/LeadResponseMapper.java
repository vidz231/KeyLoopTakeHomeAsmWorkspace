package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadAssignmentResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSummaryResponse;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadAssignment;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface LeadResponseMapper {

    @Mapping(target = "activeAssignment", source = "lead", qualifiedByName = "activeAssignment")
    @Mapping(target = "id", source = "lead.id")
    @Mapping(target = "createdAt", source = "lead.createdAt")
    @Mapping(target = "lastActivity", source = "lastActivity")
    @Mapping(target = "nextFollowUpAt", source = "nextFollowUpAt")
    LeadSummaryResponse summary(Lead lead, LeadActivity lastActivity, Instant nextFollowUpAt);

    @Mapping(target = "activeAssignment", source = "lead", qualifiedByName = "activeAssignment")
    @Mapping(target = "activities", source = "activities")
    @Mapping(target = "lastActivity", expression = "java(lastActivity(activities))")
    @Mapping(target = "nextFollowUpAt", expression = "java(nextFollowUpAt(activities))")
    LeadDetailResponse detail(Lead lead, List<LeadActivity> activities);

    @Mapping(target = "assignedToUserId", source = "assignedTo.id")
    @Mapping(target = "assignedToDisplayName", source = "assignedTo.displayName")
    @Mapping(target = "assignedByUserId", source = "assignedBy.id")
    @Mapping(target = "assignedByDisplayName", source = "assignedBy.displayName")
    LeadAssignmentResponse assignment(LeadAssignment assignment);

    @Mapping(target = "actorUserId", source = "actor.id")
    @Mapping(target = "actorDisplayName", source = "actor.displayName")
    LeadActivityResponse activity(LeadActivity activity);

    @Named("activeAssignment")
    default LeadAssignmentResponse activeAssignment(Lead lead) {
        if (lead == null || lead.getAssignments() == null) {
            return null;
        }
        return lead.getAssignments().stream()
            .filter(assignment -> assignment.getEndedAt() == null)
            .max(Comparator.comparing(LeadAssignment::getAssignedAt))
            .map(this::assignment)
            .orElse(null);
    }

    default LeadActivityResponse lastActivity(List<LeadActivity> activities) {
        if (activities == null || activities.isEmpty()) {
            return null;
        }
        return activity(activities.get(activities.size() - 1));
    }

    default Instant nextFollowUpAt(List<LeadActivity> activities) {
        if (activities == null) {
            return null;
        }
        return activities.stream()
            .map(LeadActivity::getNextFollowUpAt)
            .filter(instant -> instant != null)
            .min(Comparator.naturalOrder())
            .orElse(null);
    }
}
