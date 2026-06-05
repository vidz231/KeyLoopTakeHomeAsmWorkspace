package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort.LeadNotificationSink;
import com.keyloop.leads.lead.domain.AppUser;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultLeadNotificationStreamService implements LeadNotificationStreamService {

    private final AuthenticatedUserService authenticatedUserService;
    private final OnlineLeadNotificationPort onlineLeadNotificationPort;

    public DefaultLeadNotificationStreamService(
        AuthenticatedUserService authenticatedUserService,
        OnlineLeadNotificationPort onlineLeadNotificationPort
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.onlineLeadNotificationPort = onlineLeadNotificationPort;
    }

    @Override
    @Transactional(readOnly = true)
    public LeadNotificationStreamSubscription subscribe(Authentication authentication, LeadNotificationSink sink) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        UUID userId = user.getId();
        return new LeadNotificationStreamSubscription(userId, onlineLeadNotificationPort.subscribe(userId, sink));
    }
}
