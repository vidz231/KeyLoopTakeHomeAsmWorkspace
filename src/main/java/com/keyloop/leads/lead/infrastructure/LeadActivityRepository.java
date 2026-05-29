package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadActivity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadActivityRepository extends JpaRepository<LeadActivity, UUID> {

    List<LeadActivity> findByLeadIdOrderByOccurredAtAscCreatedAtAsc(UUID leadId);
}
