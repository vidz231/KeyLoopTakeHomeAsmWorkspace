package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.Campaign;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampaignRepository extends JpaRepository<Campaign, UUID> {

    Optional<Campaign> findByIdAndDealershipId(UUID id, UUID dealershipId);

    List<Campaign> findByDealershipIdOrderByNameAsc(UUID dealershipId);
}
