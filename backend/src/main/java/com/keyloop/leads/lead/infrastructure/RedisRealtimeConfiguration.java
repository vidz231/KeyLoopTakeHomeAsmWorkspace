package com.keyloop.leads.lead.infrastructure;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
@EnableConfigurationProperties(RedisRealtimeProperties.class)
public class RedisRealtimeConfiguration {

    @Bean
    RedisMessageListenerContainer redisMessageListenerContainer(
        RedisConnectionFactory connectionFactory,
        RedisOnlineLeadEventAdapter leadEventAdapter,
        RedisOnlineLeadNotificationAdapter leadNotificationAdapter,
        RedisRealtimeProperties properties
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(leadEventAdapter, new ChannelTopic(properties.getLeadEventsChannel()));
        container.addMessageListener(leadNotificationAdapter, new ChannelTopic(properties.getLeadNotificationsChannel()));
        return container;
    }
}
