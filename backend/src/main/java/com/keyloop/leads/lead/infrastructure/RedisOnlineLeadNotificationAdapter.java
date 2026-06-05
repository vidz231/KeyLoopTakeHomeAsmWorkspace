package com.keyloop.leads.lead.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import com.keyloop.leads.lead.application.port.OnlineLeadNotificationPort;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RedisOnlineLeadNotificationAdapter implements OnlineLeadNotificationPort, MessageListener {

    private static final String ONLINE_VALUE = "online";

    private final ConcurrentMap<UUID, CopyOnWriteArraySet<LeadNotificationSink>> sinksByUserId = new ConcurrentHashMap<>();
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final RedisRealtimeProperties properties;

    public RedisOnlineLeadNotificationAdapter(
        StringRedisTemplate redisTemplate,
        ObjectMapper objectMapper,
        RedisRealtimeProperties properties
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public OnlineLeadNotificationSubscription subscribe(UUID userId, LeadNotificationSink sink) {
        sinksByUserId.computeIfAbsent(userId, ignored -> new CopyOnWriteArraySet<>()).add(sink);
        markOnline(userId);
        return () -> unsubscribe(userId, sink);
    }

    @Override
    public Set<UUID> onlineUserIds() {
        Set<UUID> discoveredUserIds = new HashSet<>();
        ScanOptions options = ScanOptions.scanOptions()
            .match(properties.getOnlineUserKeyPrefix() + "*")
            .count(100)
            .build();

        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                UUID userId = parseUserId(cursor.next());
                if (userId != null) {
                    discoveredUserIds.add(userId);
                }
            }
        }
        return Set.copyOf(discoveredUserIds);
    }

    @Override
    public void send(UUID userId, LeadNotificationResponse notification) {
        RedisLeadNotificationMessage message = new RedisLeadNotificationMessage(userId, notification);
        redisTemplate.convertAndSend(properties.getLeadNotificationsChannel(), serialize(message));
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {
        onMessagePayload(new String(message.getBody(), StandardCharsets.UTF_8));
    }

    void onMessagePayload(String payload) {
        dispatch(deserialize(payload));
    }

    @Scheduled(fixedDelayString = "${keyloop.realtime.redis.online-user-presence-refresh-ms:30000}")
    public void refreshOnlineUserPresence() {
        sinksByUserId.keySet().forEach(this::markOnline);
    }

    private void dispatch(RedisLeadNotificationMessage message) {
        for (LeadNotificationSink sink : sinksByUserId.getOrDefault(message.userId(), new CopyOnWriteArraySet<>())) {
            try {
                sink.send(message.notification());
            } catch (Exception exception) {
                unsubscribe(message.userId(), sink);
            }
        }
    }

    private void unsubscribe(UUID userId, LeadNotificationSink sink) {
        sinksByUserId.computeIfPresent(userId, (ignored, sinks) -> {
            sinks.remove(sink);
            if (sinks.isEmpty()) {
                redisTemplate.delete(onlineUserKey(userId));
                return null;
            }
            return sinks;
        });
    }

    private void markOnline(UUID userId) {
        redisTemplate.opsForValue().set(onlineUserKey(userId), ONLINE_VALUE, properties.getOnlineUserTtl());
    }

    private String onlineUserKey(UUID userId) {
        return properties.getOnlineUserKeyPrefix() + userId;
    }

    private UUID parseUserId(String key) {
        if (!key.startsWith(properties.getOnlineUserKeyPrefix())) {
            return null;
        }
        try {
            return UUID.fromString(key.substring(properties.getOnlineUserKeyPrefix().length()));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String serialize(RedisLeadNotificationMessage message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize lead notification message", exception);
        }
    }

    private RedisLeadNotificationMessage deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, RedisLeadNotificationMessage.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to deserialize lead notification message", exception);
        }
    }
}

record RedisLeadNotificationMessage(UUID userId, LeadNotificationResponse notification) {
}
