package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadAssignment;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadAssignmentRepository extends JpaRepository<LeadAssignment, UUID> {

    @Query("""
        select a
        from LeadAssignment a
        where a.lead.id = :leadId and a.endedAt is null
        """)
    Optional<LeadAssignment> findActiveByLeadId(@Param("leadId") UUID leadId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select a
        from LeadAssignment a
        where a.lead.id = :leadId and a.endedAt is null
        """)
    Optional<LeadAssignment> findActiveByLeadIdForUpdate(@Param("leadId") UUID leadId);
}
