package com.keyloop.leads.lead.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.keyloop.leads.lead.domain.LeadActivityType;
import com.keyloop.leads.lead.domain.LeadStatus;
import org.junit.jupiter.api.Test;

class DefaultLeadStatusLifecyclePolicyTest {

    private final LeadStatusLifecyclePolicy policy = new DefaultLeadStatusLifecyclePolicy();

    @Test
    void shouldAdvanceNewLeadToContactedWhenCustomerContactActivityLogged() {
        assertThat(policy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.CALL)).isEqualTo(LeadStatus.CONTACTED);
        assertThat(policy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.EMAIL)).isEqualTo(LeadStatus.CONTACTED);
        assertThat(policy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.SMS)).isEqualTo(LeadStatus.CONTACTED);
        assertThat(policy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.MEETING)).isEqualTo(LeadStatus.CONTACTED);
    }

    @Test
    void shouldKeepNewLeadStatusWhenNoteActivityLogged() {
        assertThat(policy.statusAfterActivity(LeadStatus.NEW, LeadActivityType.NOTE)).isEqualTo(LeadStatus.NEW);
    }

    @Test
    void shouldPreserveExistingPipelineStatusWhenFollowUpActivityLogged() {
        assertThat(policy.statusAfterActivity(LeadStatus.CONTACTED, LeadActivityType.CALL)).isEqualTo(LeadStatus.CONTACTED);
        assertThat(policy.statusAfterActivity(LeadStatus.QUALIFIED, LeadActivityType.EMAIL)).isEqualTo(LeadStatus.QUALIFIED);
        assertThat(policy.statusAfterActivity(LeadStatus.APPOINTMENT_SET, LeadActivityType.SMS)).isEqualTo(LeadStatus.APPOINTMENT_SET);
        assertThat(policy.statusAfterActivity(LeadStatus.CLOSED_WON, LeadActivityType.MEETING)).isEqualTo(LeadStatus.CLOSED_WON);
        assertThat(policy.statusAfterActivity(LeadStatus.CLOSED_LOST, LeadActivityType.CALL)).isEqualTo(LeadStatus.CLOSED_LOST);
    }
}
