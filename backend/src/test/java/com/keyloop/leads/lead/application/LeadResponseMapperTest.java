package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.keyloop.leads.lead.application.contract.LeadContracts.LeadActivityResponse;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.LeadActivity;
import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class LeadResponseMapperTest {

    private final LeadResponseMapper mapper = Mappers.getMapper(LeadResponseMapper.class);

    @Test
    void shouldMapStatusChangeFieldsWhenActivityResponseBuilt() {
        UUID activityId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        AppUser actor = mock(AppUser.class);
        LeadActivity activity = mock(LeadActivity.class);
        when(actor.getId()).thenReturn(actorId);
        when(actor.getDisplayName()).thenReturn("Alice Sales");
        when(activity.getId()).thenReturn(activityId);
        when(activity.getActor()).thenReturn(actor);
        when(activity.getType()).thenReturn(LeadActivityType.STATUS_CHANGE);
        when(activity.getSummary()).thenReturn("Status changed from NEW to CONTACTED");
        when(activity.getNotes()).thenReturn("Customer replied by email");
        when(activity.getOccurredAt()).thenReturn(Instant.parse("2026-05-29T09:00:00Z"));
        when(activity.getNextFollowUpAt()).thenReturn(null);
        when(activity.getPreviousStatus()).thenReturn(LeadStatus.NEW);
        when(activity.getNewStatus()).thenReturn(LeadStatus.CONTACTED);
        when(activity.getCreatedAt()).thenReturn(Instant.parse("2026-05-29T09:00:01Z"));

        LeadActivityResponse response = mapper.activity(activity);

        assertThat(response.id()).isEqualTo(activityId);
        assertThat(response.actorUserId()).isEqualTo(actorId);
        assertThat(response.actorDisplayName()).isEqualTo("Alice Sales");
        assertThat(response.type()).isEqualTo(LeadActivityType.STATUS_CHANGE);
        assertThat(response.previousStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(response.newStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(response.notes()).isEqualTo("Customer replied by email");
    }
}
