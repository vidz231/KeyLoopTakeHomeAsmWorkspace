package com.keyloop.leads.lead.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "keyloop.realtime.redis")
public class RedisRealtimeProperties {

    private String leadEventsChannel = "keyloop:lead-events";
    private String leadNotificationsChannel = "keyloop:lead-notifications";
    private String onlineUserKeyPrefix = "keyloop:online-users:";
    private Duration onlineUserTtl = Duration.ofMinutes(1);

    public String getLeadEventsChannel() {
        return leadEventsChannel;
    }

    public void setLeadEventsChannel(String leadEventsChannel) {
        this.leadEventsChannel = leadEventsChannel;
    }

    public String getLeadNotificationsChannel() {
        return leadNotificationsChannel;
    }

    public void setLeadNotificationsChannel(String leadNotificationsChannel) {
        this.leadNotificationsChannel = leadNotificationsChannel;
    }

    public String getOnlineUserKeyPrefix() {
        return onlineUserKeyPrefix;
    }

    public void setOnlineUserKeyPrefix(String onlineUserKeyPrefix) {
        this.onlineUserKeyPrefix = onlineUserKeyPrefix;
    }

    public Duration getOnlineUserTtl() {
        return onlineUserTtl;
    }

    public void setOnlineUserTtl(Duration onlineUserTtl) {
        this.onlineUserTtl = onlineUserTtl;
    }
}
