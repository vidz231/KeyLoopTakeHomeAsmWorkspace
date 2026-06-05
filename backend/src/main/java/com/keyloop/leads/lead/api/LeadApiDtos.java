package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadClosureDecision;
import com.keyloop.leads.lead.domain.LeadPriority;
import com.keyloop.leads.lead.domain.LeadStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class LeadApiDtos {

    private LeadApiDtos() {
    }

    public record ApiEnvelope<T>(T data, String message, int statusCode) {
        public static <T> ApiEnvelope<T> ok(T data) {
            return new ApiEnvelope<>(data, "OK", 200);
        }
    }

    public record CustomerRequest(
        @NotBlank @Size(max = 120) String firstName,
        @NotBlank @Size(max = 120) String lastName,
        @Size(max = 320) String email,
        @Size(max = 40) String phone
    ) {
    }

    public record VehicleRequest(
        @Size(max = 17) String vin,
        @NotBlank @Size(max = 80) String make,
        @NotBlank @Size(max = 80) String model,
        Integer modelYear,
        @Size(max = 40) String registrationNumber
    ) {
    }

    public record CreateLeadRequest(
        @Valid @NotNull CustomerRequest customer,
        @Valid @NotNull VehicleRequest vehicle,
        @NotBlank @Size(max = 50) String sourceCode,
        UUID campaignId,
        LeadPriority priority,
        @Size(max = 2000) String inquiryMessage,
        Instant receivedAt
    ) {
    }

    public record UpdateLeadStatusRequest(
        @NotNull LeadStatus status,
        @Size(max = 2000) String reason
    ) {
    }

    public record CreateLeadClosureRequestRequest(
        @NotNull LeadStatus requestedStatus,
        @NotBlank @Size(max = 2000) String reason
    ) {
    }

    public record ReviewLeadClosureRequestRequest(
        @NotNull LeadClosureDecision decision,
        @Size(max = 2000) String reviewerNote
    ) {
    }

    public record AssignLeadRequest(@NotNull UUID assignedToUserId) {
    }

    public record CreateLeadActivityRequest(
        @NotNull LeadActivityType type,
        @NotBlank @Size(max = 220) String summary,
        @Size(max = 2000) String notes,
        Instant occurredAt,
        Instant nextFollowUpAt,
        UUID completedFollowUpId
    ) {
    }
}
