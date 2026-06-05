package com.keyloop.leads.lead.application.contract;

import com.keyloop.leads.lead.domain.CampaignStatus;
import com.keyloop.leads.lead.domain.LeadClosureDecision;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import com.keyloop.leads.lead.domain.LeadPriority;
import com.keyloop.leads.lead.domain.LeadSourceChannel;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LeadContracts {

    private LeadContracts() {
    }

    public record PagedResponse<T>(
        List<T> items,
        int page,
        int limit,
        long totalItems,
        int totalPages,
        boolean hasMore
    ) {
    }

    public record CustomerCommand(
        String firstName,
        String lastName,
        String email,
        String phone
    ) {
    }

    public record VehicleCommand(
        String vin,
        String make,
        String model,
        Integer modelYear,
        String registrationNumber
    ) {
    }

    public record CreateLeadCommand(
        CustomerCommand customer,
        VehicleCommand vehicle,
        String sourceCode,
        UUID campaignId,
        LeadPriority priority,
        String inquiryMessage,
        Instant receivedAt
    ) {
    }

    public record UpdateLeadStatusCommand(LeadStatus status, String reason) {
    }

    public record CreateLeadClosureRequestCommand(LeadStatus requestedStatus, String reason) {
    }

    public record ReviewLeadClosureRequestCommand(LeadClosureDecision decision, String reviewerNote) {
    }

    public record AssignLeadCommand(UUID assignedToUserId) {
    }

    public record CreateLeadActivityCommand(
        LeadActivityType type,
        String summary,
        String notes,
        Instant occurredAt,
        Instant nextFollowUpAt,
        UUID completedFollowUpId
    ) {
    }

    public record CustomerResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone
    ) {
    }

    public record VehicleResponse(
        UUID id,
        String vin,
        String make,
        String model,
        Integer modelYear,
        String registrationNumber
    ) {
    }

    public record LeadSourceResponse(
        UUID id,
        String code,
        String name,
        LeadSourceChannel channel
    ) {
    }

    public record CampaignResponse(
        UUID id,
        String name,
        CampaignStatus status,
        Instant startsAt,
        Instant endsAt
    ) {
    }

    public record DealershipResponse(
        UUID id,
        String code,
        String name,
        String timezone
    ) {
    }

    public record CurrentUserResponse(
        UUID id,
        String displayName,
        String email,
        UserRole role,
        DealershipResponse dealership
    ) {
    }

    public record AppUserOptionResponse(
        UUID id,
        String displayName,
        String email,
        UserRole role
    ) {
    }

    public record EnumOptionResponse(
        String value,
        String label
    ) {
    }

    public record ReferenceDataResponse(
        CurrentUserResponse currentUser,
        List<AppUserOptionResponse> salesUsers,
        List<LeadSourceResponse> sources,
        List<CampaignResponse> campaigns,
        List<EnumOptionResponse> statuses,
        List<EnumOptionResponse> priorities,
        List<EnumOptionResponse> activityTypes
    ) {
    }

    public record DashboardSummaryResponse(
        long totalLeads,
        long newLeads,
        long contactedLeads,
        long unassignedLeads,
        long followUpsDue,
        long closureRequestsPending
    ) {
    }

    public record LeadAssignmentResponse(
        UUID id,
        UUID assignedToUserId,
        String assignedToDisplayName,
        UUID assignedByUserId,
        String assignedByDisplayName,
        Instant assignedAt,
        Instant endedAt
    ) {
    }

    public record LeadActivityResponse(
        UUID id,
        UUID actorUserId,
        String actorDisplayName,
        LeadActivityType type,
        String summary,
        String notes,
        Instant occurredAt,
        Instant nextFollowUpAt,
        LeadStatus previousStatus,
        LeadStatus newStatus,
        Instant createdAt
    ) {
    }

    public record LeadFollowUpResponse(
        UUID id,
        UUID leadId,
        UUID createdFromActivityId,
        UUID completionActivityId,
        Instant dueAt,
        LeadFollowUpStatus status,
        UUID completedByUserId,
        String completedByDisplayName,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    public record LeadClosureRequestResponse(
        UUID id,
        UUID leadId,
        LeadStatus requestedStatus,
        String reason,
        UUID requestedByUserId,
        String requestedByDisplayName,
        LeadClosureRequestStatus status,
        UUID reviewedByUserId,
        String reviewedByDisplayName,
        Instant reviewedAt,
        String reviewerNote,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    public record LeadSummaryResponse(
        UUID id,
        LeadStatus status,
        LeadPriority priority,
        CustomerResponse customer,
        VehicleResponse vehicle,
        LeadSourceResponse source,
        CampaignResponse campaign,
        LeadAssignmentResponse activeAssignment,
        LeadActivityResponse lastActivity,
        LeadFollowUpResponse nextOpenFollowUp,
        LeadClosureRequestResponse pendingClosureRequest,
        Instant nextFollowUpAt,
        Instant receivedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    public record LeadDetailResponse(
        UUID id,
        LeadStatus status,
        LeadPriority priority,
        CustomerResponse customer,
        VehicleResponse vehicle,
        LeadSourceResponse source,
        CampaignResponse campaign,
        LeadAssignmentResponse activeAssignment,
        LeadActivityResponse lastActivity,
        LeadFollowUpResponse nextOpenFollowUp,
        LeadClosureRequestResponse pendingClosureRequest,
        Instant nextFollowUpAt,
        String inquiryMessage,
        Instant receivedAt,
        Instant createdAt,
        Instant updatedAt,
        List<LeadActivityResponse> activities,
        List<LeadFollowUpResponse> followUps
    ) {
    }
}
