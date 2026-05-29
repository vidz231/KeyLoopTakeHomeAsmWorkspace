package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.Campaign;
import java.util.Optional;
import java.util.UUID;

public interface CampaignPort {

    Optional<Campaign> findByIdAndDealership(UUID campaignId, UUID dealershipId);
}
