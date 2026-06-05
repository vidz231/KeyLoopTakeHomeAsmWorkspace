package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadClosureRequest;
import com.keyloop.leads.lead.domain.LeadClosureRequestStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadClosureRequestRepository extends JpaRepository<LeadClosureRequest, UUID> {

    Optional<LeadClosureRequest> findFirstByLeadIdAndStatus(UUID leadId, LeadClosureRequestStatus status);
}
