package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.CampaignPort;
import com.keyloop.leads.lead.domain.Campaign;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaCampaignAdapter implements CampaignPort {

    private final CampaignRepository repository;

    public JpaCampaignAdapter(CampaignRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Campaign> findByIdAndDealership(UUID campaignId, UUID dealershipId) {
        return repository.findByIdAndDealershipId(campaignId, dealershipId);
    }

    @Override
    public List<Campaign> findByDealership(UUID dealershipId) {
        return repository.findByDealershipIdOrderByNameAsc(dealershipId);
    }
}
