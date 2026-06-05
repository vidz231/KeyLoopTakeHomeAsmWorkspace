package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadAssignmentResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadClosureRequestResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadFollowUpResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSummaryResponse;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadFollowUp;
import java.util.Comparator;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface LeadResponseMapper {

    @Mapping(target = "activeAssignment", source = "lead", qualifiedByName = "activeAssignment")
    @Mapping(target = "id", source = "lead.id")
    @Mapping(target = "status", source = "lead.status")
    @Mapping(target = "priority", source = "lead.priority")
    @Mapping(target = "createdAt", source = "lead.createdAt")
    @Mapping(target = "updatedAt", source = "lead.updatedAt")
    @Mapping(target = "lastActivity", source = "lastActivity")
    @Mapping(target = "nextOpenFollowUp", source = "nextOpenFollowUp")
    @Mapping(target = "pendingClosureRequest", source = "pendingClosureRequest")
    @Mapping(target = "nextFollowUpAt", expression = "java(nextFollowUpAt(nextOpenFollowUp))")
    LeadSummaryResponse summary(
        Lead lead,
        LeadActivity lastActivity,
        LeadFollowUp nextOpenFollowUp,
        LeadClosureRequest pendingClosureRequest
    );

    @Mapping(target = "activeAssignment", source = "lead", qualifiedByName = "activeAssignment")
    @Mapping(target = "id", source = "lead.id")
    @Mapping(target = "status", source = "lead.status")
    @Mapping(target = "priority", source = "lead.priority")
    @Mapping(target = "customer", source = "lead.customer")
    @Mapping(target = "vehicle", source = "lead.vehicle")
    @Mapping(target = "source", source = "lead.source")
    @Mapping(target = "campaign", source = "lead.campaign")
    @Mapping(target = "inquiryMessage", source = "lead.inquiryMessage")
    @Mapping(target = "receivedAt", source = "lead.receivedAt")
    @Mapping(target = "createdAt", source = "lead.createdAt")
    @Mapping(target = "updatedAt", source = "lead.updatedAt")
    @Mapping(target = "activities", source = "activities")
    @Mapping(target = "followUps", source = "followUps")
    @Mapping(target = "pendingClosureRequest", source = "pendingClosureRequest")
    @Mapping(target = "lastActivity", expression = "java(lastActivity(activities))")
    @Mapping(target = "nextOpenFollowUp", expression = "java(nextOpenFollowUp(followUps))")
    @Mapping(target = "nextFollowUpAt", expression = "java(nextFollowUpAt(nextOpenFollowUp(followUps)))")
    LeadDetailResponse detail(
        Lead lead,
        List<LeadActivity> activities,
        List<LeadFollowUp> followUps,
        LeadClosureRequest pendingClosureRequest
    );

    @Mapping(target = "assignedToUserId", source = "assignedTo.id")
    @Mapping(target = "assignedToDisplayName", source = "assignedTo.displayName")
    @Mapping(target = "assignedByUserId", source = "assignedBy.id")
    @Mapping(target = "assignedByDisplayName", source = "assignedBy.displayName")
    LeadAssignmentResponse assignment(LeadAssignment assignment);

    @Mapping(target = "actorUserId", source = "actor.id")
    @Mapping(target = "actorDisplayName", source = "actor.displayName")
    LeadActivityResponse activity(LeadActivity activity);

    @Mapping(target = "leadId", source = "lead.id")
    @Mapping(target = "createdFromActivityId", source = "createdFromActivity.id")
    @Mapping(target = "completionActivityId", source = "completionActivity.id")
    @Mapping(target = "completedByUserId", source = "completedBy.id")
    @Mapping(target = "completedByDisplayName", source = "completedBy.displayName")
    LeadFollowUpResponse followUp(LeadFollowUp followUp);

    @Mapping(target = "leadId", source = "lead.id")
    @Mapping(target = "requestedByUserId", source = "requestedBy.id")
    @Mapping(target = "requestedByDisplayName", source = "requestedBy.displayName")
    @Mapping(target = "reviewedByUserId", source = "reviewedBy.id")
    @Mapping(target = "reviewedByDisplayName", source = "reviewedBy.displayName")
    LeadClosureRequestResponse closureRequest(LeadClosureRequest request);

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

    default LeadFollowUpResponse nextOpenFollowUp(List<LeadFollowUp> followUps) {
        if (followUps == null) {
            return null;
        }
        return followUps.stream()
            .filter(followUp -> followUp.getCompletedAt() == null)
            .min(Comparator.comparing(LeadFollowUp::getDueAt))
            .map(this::followUp)
            .orElse(null);
    }

    default java.time.Instant nextFollowUpAt(LeadFollowUp followUp) {
        return followUp == null ? null : followUp.getDueAt();
    }

    default java.time.Instant nextFollowUpAt(LeadFollowUpResponse followUp) {
        return followUp == null ? null : followUp.dueAt();
    }
}
