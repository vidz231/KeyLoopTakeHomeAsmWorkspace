package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.application.AuthenticatedUserService;
import com.keyloop.leads.lead.application.LeadNotificationInboxService;
import com.keyloop.leads.lead.api.LeadApiDtos.ApiEnvelope;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.MarkAllNotificationsReadResponse;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.NotificationListResponse;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort.OnlineLeadNotificationSubscription;
import com.keyloop.leads.lead.domain.AppUser;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/notifications")
public class LeadNotificationController {

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadNotificationInboxService leadNotificationInboxService;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;

    public LeadNotificationController(
        AuthenticatedUserService authenticatedUserService,
        LeadNotificationInboxService leadNotificationInboxService,
        OnlineLeadNotificationPort onlineLeadNotificationPort
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadNotificationInboxService = leadNotificationInboxService;
        this.onlineLeadNotificationPort = onlineLeadNotificationPort;
    }

    @GetMapping
    public ApiEnvelope<NotificationListResponse> notifications(
        Authentication authentication,
        @RequestParam(defaultValue = "false") boolean unreadOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiEnvelope.ok(leadNotificationInboxService.notifications(authentication, unreadOnly, page, limit));
    }

    @PatchMapping("/{notificationId}/read")
    public ApiEnvelope<LeadNotificationResponse> markRead(
        Authentication authentication,
        @PathVariable UUID notificationId
    ) {
        return ApiEnvelope.ok(leadNotificationInboxService.markRead(authentication, notificationId));
    }

    @PatchMapping("/read-all")
    public ApiEnvelope<MarkAllNotificationsReadResponse> markAllRead(Authentication authentication) {
        return ApiEnvelope.ok(leadNotificationInboxService.markAllRead(authentication));
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication authentication) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        SseEmitter emitter = new SseEmitter(0L);
        OnlineLeadNotificationSubscription subscription = onlineLeadNotificationPort.subscribe(
            user.getId(),
            notification -> emitter.send(SseEmitter.event()
                .name("lead-status-changed")
                .data(notification))
        );

        emitter.onCompletion(subscription::close);
        emitter.onTimeout(subscription::close);
        emitter.onError(ignored -> subscription.close());

        try {
            emitter.send(SseEmitter.event()
                .name("connected")
                .data(Map.of("userId", user.getId())));
        } catch (IOException | RuntimeException exception) {
            subscription.close();
            emitter.completeWithError(exception);
        }
        return emitter;
    }
}
