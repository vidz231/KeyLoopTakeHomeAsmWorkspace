package com.keyloop.leads.lead.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SalesFunnelLeadStatusTransitionPolicyTest {

    private final LeadStatusTransitionPolicy policy = new SalesFunnelLeadStatusTransitionPolicy();

    @Test
    void shouldAllowNextStatusWhenTransitionFollowsSalesFunnel() {
        assertThat(policy.canTransition(LeadStatus.NEW, LeadStatus.CONTACTED)).isTrue();
        assertThat(policy.canTransition(LeadStatus.CONTACTED, LeadStatus.QUALIFIED)).isTrue();
        assertThat(policy.canTransition(LeadStatus.QUALIFIED, LeadStatus.APPOINTMENT_SET)).isTrue();
        assertThat(policy.canTransition(LeadStatus.APPOINTMENT_SET, LeadStatus.CLOSED_WON)).isTrue();
    }

    @Test
    void shouldAllowClosedLostWhenLeadIsActive() {
        assertThat(policy.canTransition(LeadStatus.NEW, LeadStatus.CLOSED_LOST)).isTrue();
        assertThat(policy.canTransition(LeadStatus.CONTACTED, LeadStatus.CLOSED_LOST)).isTrue();
        assertThat(policy.canTransition(LeadStatus.QUALIFIED, LeadStatus.CLOSED_LOST)).isTrue();
        assertThat(policy.canTransition(LeadStatus.APPOINTMENT_SET, LeadStatus.CLOSED_LOST)).isTrue();
    }

    @Test
    void shouldRejectClosedWonWhenAppointmentHasNotBeenSet() {
        assertThat(policy.canTransition(LeadStatus.NEW, LeadStatus.CLOSED_WON)).isFalse();
        assertThat(policy.canTransition(LeadStatus.CONTACTED, LeadStatus.CLOSED_WON)).isFalse();
        assertThat(policy.canTransition(LeadStatus.QUALIFIED, LeadStatus.CLOSED_WON)).isFalse();
    }

    @Test
    void shouldRejectStatusChangeWhenLeadIsClosed() {
        assertThat(policy.canTransition(LeadStatus.CLOSED_WON, LeadStatus.CONTACTED)).isFalse();
        assertThat(policy.canTransition(LeadStatus.CLOSED_WON, LeadStatus.CLOSED_LOST)).isFalse();
        assertThat(policy.canTransition(LeadStatus.CLOSED_LOST, LeadStatus.CONTACTED)).isFalse();
        assertThat(policy.canTransition(LeadStatus.CLOSED_LOST, LeadStatus.CLOSED_WON)).isFalse();
    }
}
