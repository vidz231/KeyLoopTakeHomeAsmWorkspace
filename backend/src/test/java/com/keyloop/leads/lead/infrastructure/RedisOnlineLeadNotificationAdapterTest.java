package com.keyloop.leads.lead.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.keyloop.leads.lead.application.contract.LeadNotificationContracts.LeadNotificationResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class RedisOnlineLeadNotificationAdapterTest {

    private static final String CHANNEL = "test:lead-notifications";
    private static final String ONLINE_KEY_PREFIX = "test:online:";
    private static final Duration ONLINE_TTL = Duration.ofMinutes(1);

    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    private final ObjectMapper objectMapper = objectMapper();
    private final RedisRealtimeProperties properties = properties();
    private final RedisOnlineLeadNotificationAdapter adapter = new RedisOnlineLeadNotificationAdapter(
        redisTemplate,
        objectMapper,
        properties
    );

    @Test
    void shouldPublishNotificationMessageWhenSendRequested() throws Exception {
        UUID userId = UUID.randomUUID();
        LeadNotificationResponse notification = notification();

        adapter.send(userId, notification);

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisTemplate).convertAndSend(eq(CHANNEL), messageCaptor.capture());
        RedisLeadNotificationMessage published = objectMapper.readValue(
            messageCaptor.getValue(),
            RedisLeadNotificationMessage.class
        );
        assertThat(published.userId()).isEqualTo(userId);
        assertThat(published.notification()).isEqualTo(notification);
    }

    @Test
    void shouldDeliverNotificationToSubscribedUserWhenRedisMessageReceived() throws Exception {
        UUID userId = UUID.randomUUID();
        LeadNotificationResponse notification = notification();
        List<LeadNotificationResponse> received = new ArrayList<>();
        stubValueOperations();
        adapter.subscribe(userId, received::add);

        adapter.onMessagePayload(objectMapper.writeValueAsString(new RedisLeadNotificationMessage(userId, notification)));

        assertThat(received).containsExactly(notification);
    }

    @Test
    void shouldTrackOnlineUserInRedisWhenSubscriberConnects() {
        UUID userId = UUID.randomUUID();
        ValueOperations<String, String> valueOperations = stubValueOperations();

        adapter.subscribe(userId, ignored -> {});

        verify(valueOperations).set(ONLINE_KEY_PREFIX + userId, "online", ONLINE_TTL);
    }

    @Test
    void shouldRemoveOnlineUserWhenLastSubscriptionCloses() {
        UUID userId = UUID.randomUUID();
        stubValueOperations();
        var firstSubscription = adapter.subscribe(userId, ignored -> {});
        var secondSubscription = adapter.subscribe(userId, ignored -> {});

        firstSubscription.close();
        verify(redisTemplate, never()).delete(ONLINE_KEY_PREFIX + userId);

        secondSubscription.close();

        verify(redisTemplate).delete(ONLINE_KEY_PREFIX + userId);
    }

    private ValueOperations<String, String> stubValueOperations() {
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        return valueOperations;
    }

    private LeadNotificationResponse notification() {
        return new LeadNotificationResponse(
            "LEAD_STATUS_CHANGED",
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            Map.of("newStatus", "CONTACTED"),
            Instant.parse("2026-05-29T09:00:00Z"),
            null,
            null
        );
    }

    private static RedisRealtimeProperties properties() {
        RedisRealtimeProperties properties = new RedisRealtimeProperties();
        properties.setLeadNotificationsChannel(CHANNEL);
        properties.setOnlineUserKeyPrefix(ONLINE_KEY_PREFIX);
        properties.setOnlineUserTtl(ONLINE_TTL);
        return properties;
    }

    private static ObjectMapper objectMapper() {
        return new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}
