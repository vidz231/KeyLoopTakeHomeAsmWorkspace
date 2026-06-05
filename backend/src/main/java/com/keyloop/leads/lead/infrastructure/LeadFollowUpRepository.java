package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadFollowUp;
import com.keyloop.leads.lead.domain.LeadFollowUpStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadFollowUpRepository extends JpaRepository<LeadFollowUp, UUID> {

    Optional<LeadFollowUp> findFirstByLeadIdAndStatusOrderByDueAtAscCreatedAtAsc(
        UUID leadId,
        LeadFollowUpStatus status
    );

    @Query("""
        select followUp
        from LeadFollowUp followUp
        where followUp.lead.id = :leadId
        order by
          case when followUp.completedAt is null then 0 else 1 end,
          followUp.dueAt asc,
          followUp.createdAt asc
        """)
    List<LeadFollowUp> findByLeadIdForDetail(@Param("leadId") UUID leadId);
}
