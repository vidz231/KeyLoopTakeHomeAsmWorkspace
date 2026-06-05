package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.api.LeadApiDtos.ApiEnvelope;
import com.keyloop.leads.lead.api.LeadApiDtos.AssignLeadRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.CreateLeadClosureRequestRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.CreateLeadActivityRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.CreateLeadRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.ReviewLeadClosureRequestRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.UpdateLeadStatusRequest;
import com.keyloop.leads.lead.application.contract.LeadContracts.AssignLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadActivityCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CreateLeadCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CustomerCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.DashboardSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadAssignmentResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadClosureRequestResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadDetailResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.LeadSummaryResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.PagedResponse;
import com.keyloop.leads.lead.application.contract.LeadContracts.ReviewLeadClosureRequestCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.UpdateLeadStatusCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.VehicleCommand;
import com.keyloop.leads.lead.application.LeadActivityService;
import com.keyloop.leads.lead.application.LeadAssignmentService;
import com.keyloop.leads.lead.application.LeadClosureRequestService;
import com.keyloop.leads.lead.application.LeadRealtimeService;
import com.keyloop.leads.lead.application.LeadService;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscription;
import com.keyloop.leads.lead.domain.LeadStatus;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/leads")
public class LeadController {

    private final LeadService leadService;
    private final LeadActivityService leadActivityService;
    private final LeadAssignmentService leadAssignmentService;
    private final LeadClosureRequestService leadClosureRequestService;
    private final LeadRealtimeService leadRealtimeService;

    public LeadController(
        LeadService leadService,
        LeadActivityService leadActivityService,
        LeadAssignmentService leadAssignmentService,
        LeadClosureRequestService leadClosureRequestService,
        LeadRealtimeService leadRealtimeService
    ) {
        this.leadService = leadService;
        this.leadActivityService = leadActivityService;
        this.leadAssignmentService = leadAssignmentService;
        this.leadClosureRequestService = leadClosureRequestService;
        this.leadRealtimeService = leadRealtimeService;
    }

    @GetMapping
    public ApiEnvelope<PagedResponse<LeadSummaryResponse>> leads(
        Authentication authentication,
        @RequestParam(required = false) LeadStatus status,
        @RequestParam(required = false) String sourceCode,
        @RequestParam(required = false) UUID campaignId,
        @RequestParam(required = false) UUID assignedUserId,
        @RequestParam(defaultValue = "false") boolean followUpDue,
        @RequestParam(defaultValue = "false") boolean closurePending,
        @RequestParam(name = "q", required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiEnvelope.ok(leadService.listLeads(
            authentication,
            status,
            sourceCode,
            campaignId,
            assignedUserId,
            followUpDue,
            closurePending,
            search,
            page,
            limit
        ));
    }

    @GetMapping("/dashboard-summary")
    public ApiEnvelope<DashboardSummaryResponse> dashboardSummary(Authentication authentication) {
        return ApiEnvelope.ok(leadService.dashboardSummary(authentication));
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(Authentication authentication) {
        SseEmitter emitter = new SseEmitter(0L);
        AtomicReference<LeadEventSubscription> subscriptionRef = new AtomicReference<>();
        Runnable cleanup = () -> {
            LeadEventSubscription subscription = subscriptionRef.getAndSet(null);
            if (subscription != null) {
                subscription.close();
            }
        };

        LeadEventSubscription subscription = leadRealtimeService.subscribe(authentication, event ->
            emitter.send(SseEmitter.event()
                .id(event.eventId().toString())
                .name("lead-changed")
                .data(event))
        );
        subscriptionRef.set(subscription);

        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(error -> cleanup.run());

        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("status", "connected")));
        } catch (IOException exception) {
            cleanup.run();
            emitter.completeWithError(exception);
        }
        return emitter;
    }

    @PostMapping
    public ApiEnvelope<LeadDetailResponse> createLead(
        Authentication authentication,
        @Valid @RequestBody CreateLeadRequest request
    ) {
        return ApiEnvelope.ok(leadService.createLead(authentication, toCommand(request)));
    }

    @GetMapping("/{leadId}")
    public ApiEnvelope<LeadDetailResponse> lead(
        Authentication authentication,
        @PathVariable UUID leadId
    ) {
        return ApiEnvelope.ok(leadService.leadDetail(authentication, leadId));
    }

    @PatchMapping("/{leadId}/status")
    public ApiEnvelope<LeadDetailResponse> updateStatus(
        Authentication authentication,
        @PathVariable UUID leadId,
        @Valid @RequestBody UpdateLeadStatusRequest request
    ) {
        return ApiEnvelope.ok(leadService.updateStatus(
            authentication,
            leadId,
            new UpdateLeadStatusCommand(request.status(), request.reason())
        ));
    }

    @PatchMapping("/{leadId}/assignment")
    public ApiEnvelope<LeadAssignmentResponse> assignLead(
        Authentication authentication,
        @PathVariable UUID leadId,
        @Valid @RequestBody AssignLeadRequest request
    ) {
        return ApiEnvelope.ok(leadAssignmentService.assignLead(authentication, leadId, new AssignLeadCommand(request.assignedToUserId())));
    }

    @PostMapping("/{leadId}/activities")
    public ApiEnvelope<LeadActivityResponse> logActivity(
        Authentication authentication,
        @PathVariable UUID leadId,
        @Valid @RequestBody CreateLeadActivityRequest request
    ) {
        return ApiEnvelope.ok(leadActivityService.logActivity(authentication, leadId, toCommand(request)));
    }

    @PostMapping("/{leadId}/closure-requests")
    public ApiEnvelope<LeadClosureRequestResponse> requestClosure(
        Authentication authentication,
        @PathVariable UUID leadId,
        @Valid @RequestBody CreateLeadClosureRequestRequest request
    ) {
        return ApiEnvelope.ok(leadClosureRequestService.requestClosure(
            authentication,
            leadId,
            new CreateLeadClosureRequestCommand(request.requestedStatus(), request.reason())
        ));
    }

    @PatchMapping("/{leadId}/closure-requests/{requestId}")
    public ApiEnvelope<LeadDetailResponse> reviewClosureRequest(
        Authentication authentication,
        @PathVariable UUID leadId,
        @PathVariable UUID requestId,
        @Valid @RequestBody ReviewLeadClosureRequestRequest request
    ) {
        return ApiEnvelope.ok(leadClosureRequestService.reviewClosureRequest(
            authentication,
            leadId,
            requestId,
            new ReviewLeadClosureRequestCommand(request.decision(), request.reviewerNote())
        ));
    }

    private CreateLeadCommand toCommand(CreateLeadRequest request) {
        return new CreateLeadCommand(
            new CustomerCommand(
                request.customer().firstName(),
                request.customer().lastName(),
                request.customer().email(),
                request.customer().phone()
            ),
            new VehicleCommand(
                request.vehicle().vin(),
                request.vehicle().make(),
                request.vehicle().model(),
                request.vehicle().modelYear(),
                request.vehicle().registrationNumber()
            ),
            request.sourceCode(),
            request.campaignId(),
            request.priority(),
            request.inquiryMessage(),
            request.receivedAt()
        );
    }

    private CreateLeadActivityCommand toCommand(CreateLeadActivityRequest request) {
        return new CreateLeadActivityCommand(
            request.type(),
            request.summary(),
            request.notes(),
            request.occurredAt(),
            request.nextFollowUpAt(),
            request.completedFollowUpId()
        );
    }
}
