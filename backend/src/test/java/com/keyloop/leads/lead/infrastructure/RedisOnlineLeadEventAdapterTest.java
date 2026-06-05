package com.keyloop.leads.lead.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangedEvent;
import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangeType;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventPublication;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscriber;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;

class RedisOnlineLeadEventAdapterTest {

    private static final String CHANNEL = "test:lead-events";

    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    private final ObjectMapper objectMapper = objectMapper();
    private final RedisRealtimeProperties properties = properties();
    private final RedisOnlineLeadEventAdapter adapter = new RedisOnlineLeadEventAdapter(
        redisTemplate,
        objectMapper,
        properties
    );

    @Test
    void shouldPublishLeadEventMessageWhenPublicationSubmitted() throws Exception {
        LeadEventPublication publication = publication(UUID.randomUUID(), Set.of(UUID.randomUUID()));

        adapter.publish(publication);

        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisTemplate).convertAndSend(eq(CHANNEL), messageCaptor.capture());
        LeadEventPublication published = objectMapper.readValue(messageCaptor.getValue(), LeadEventPublication.class);
        assertThat(published.dealershipId()).isEqualTo(publication.dealershipId());
        assertThat(published.salesUserIds()).isEqualTo(publication.salesUserIds());
        assertThat(published.event()).isEqualTo(publication.event());
    }

    @Test
    void shouldDeliverLeadEventsToManagersAndScopedSalespeopleWhenRedisMessageReceived() throws Exception {
        UUID dealershipId = UUID.randomUUID();
        UUID assignedSalesUserId = UUID.randomUUID();
        UUID unassignedSalesUserId = UUID.randomUUID();
        List<LeadChangedEvent> managerEvents = new ArrayList<>();
        List<LeadChangedEvent> assignedSalesEvents = new ArrayList<>();
        List<LeadChangedEvent> unassignedSalesEvents = new ArrayList<>();
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            UUID.randomUUID(),
            dealershipId,
            UserRole.MANAGER,
            managerEvents::add
        ));
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            assignedSalesUserId,
            dealershipId,
            UserRole.SALES,
            assignedSalesEvents::add
        ));
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            unassignedSalesUserId,
            dealershipId,
            UserRole.SALES,
            unassignedSalesEvents::add
        ));

        adapter.onMessagePayload(objectMapper.writeValueAsString(publication(dealershipId, Set.of(assignedSalesUserId))));

        assertThat(managerEvents).hasSize(1);
        assertThat(assignedSalesEvents).hasSize(1);
        assertThat(unassignedSalesEvents).isEmpty();
    }

    @Test
    void shouldRemoveSubscriberWhenSseSendFails() throws Exception {
        UUID dealershipId = UUID.randomUUID();
        UUID salesUserId = UUID.randomUUID();
        AtomicInteger attempts = new AtomicInteger();
        adapter.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            salesUserId,
            dealershipId,
            UserRole.SALES,
            event -> {
                attempts.incrementAndGet();
                throw new IOException("disconnected");
            }
        ));

        String payload = objectMapper.writeValueAsString(publication(dealershipId, Set.of(salesUserId)));
        adapter.onMessagePayload(payload);
        adapter.onMessagePayload(payload);

        assertThat(attempts).hasValue(1);
    }

    private LeadEventPublication publication(UUID dealershipId, Set<UUID> salesUserIds) {
        return new LeadEventPublication(
            dealershipId,
            salesUserIds,
            new LeadChangedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                LeadChangeType.STATUS_CHANGED,
                Instant.parse("2026-05-29T09:00:00Z"),
                LeadStatus.CONTACTED
            )
        );
    }

    private static RedisRealtimeProperties properties() {
        RedisRealtimeProperties properties = new RedisRealtimeProperties();
        properties.setLeadEventsChannel(CHANNEL);
        return properties;
    }

    private static ObjectMapper objectMapper() {
        return new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}
