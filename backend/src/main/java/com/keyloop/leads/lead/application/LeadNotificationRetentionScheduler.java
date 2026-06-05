package com.keyloop.leads.lead.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LeadNotificationRetentionScheduler {

    private final LeadNotificationInboxService leadNotificationInboxService;

    public LeadNotificationRetentionScheduler(LeadNotificationInboxService leadNotificationInboxService) {
        this.leadNotificationInboxService = leadNotificationInboxService;
    }

    @Scheduled(cron = "0 0 2 * * *", zone = "UTC")
    public void deleteExpiredReadNotifications() {
        leadNotificationInboxService.deleteExpiredReadNotifications();
    }
}
