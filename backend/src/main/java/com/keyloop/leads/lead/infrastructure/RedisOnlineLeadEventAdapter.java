package com.keyloop.leads.lead.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort;
import com.keyloop.leads.lead.domain.UserRole;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisOnlineLeadEventAdapter implements OnlineLeadEventPort, MessageListener {

    private final ConcurrentMap<UUID, LeadEventSubscriber> subscribers = new ConcurrentHashMap<>();
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RedisRealtimeProperties properties;

    public RedisOnlineLeadEventAdapter(
        StringRedisTemplate redisTemplate,
        ObjectMapper objectMapper,
        RedisRealtimeProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public LeadEventSubscription subscribe(LeadEventSubscriber subscriber) {
        subscribers.put(subscriber.subscriberId(), subscriber);
        return () -> subscribers.remove(subscriber.subscriberId());
    }

    @Override
    public void publish(LeadEventPublication publication) {
        redisTemplate.convertAndSend(properties.getLeadEventsChannel(), serialize(publication));
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        onMessagePayload(new String(message.getBody(), StandardCharsets.UTF_8));
    }

    void onMessagePayload(String payload) {
        dispatch(deserialize(payload));
    }

    private void dispatch(LeadEventPublication publication) {
        subscribers.values().forEach(subscriber -> {
            if (!shouldReceive(subscriber, publication)) {
                return;
            }
            try {
                subscriber.sink().send(publication.event());
            } catch (Exception exception) {
                subscribers.remove(subscriber.subscriberId());
            }
        });
    }

    private boolean shouldReceive(LeadEventSubscriber subscriber, LeadEventPublication publication) {
        if (!subscriber.dealershipId().equals(publication.dealershipId())) {
            return false;
        }
        if (subscriber.role() == UserRole.MANAGER || subscriber.role() == UserRole.ADMIN) {
            return true;
        }
        return subscriber.role() == UserRole.SALES && publication.salesUserIds().contains(subscriber.userId());
    }

    private String serialize(LeadEventPublication publication) {
        try {
            return objectMapper.writeValueAsString(publication);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize lead event publication", exception);
        }
    }

    private LeadEventPublication deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, LeadEventPublication.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize lead event publication", exception);
        }
    }
}
