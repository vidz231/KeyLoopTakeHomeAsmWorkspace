package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.LeadStatusTransitionPolicy;
import com.keyloop.leads.lead.domain.SalesFunnelLeadStatusTransitionPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LeadStatusTransitionConfiguration {

    @Bean
    LeadStatusTransitionPolicy leadStatusTransitionPolicy() {
        return new SalesFunnelLeadStatusTransitionPolicy();
    }
}
