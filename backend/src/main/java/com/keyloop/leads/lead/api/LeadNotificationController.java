package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.application.AuthenticatedUserService;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort.OnlineLeadNotificationSubscription;
import com.keyloop.leads.lead.domain.AppUser;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/notifications")
public class LeadNotificationController {

    private final AuthenticatedUserService authenticatedUserService;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;

    public LeadNotificationController(
        AuthenticatedUserService authenticatedUserService,
        OnlineLeadNotificationPort onlineLeadNotificationPort
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.onlineLeadNotificationPort = onlineLeadNotificationPort;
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
