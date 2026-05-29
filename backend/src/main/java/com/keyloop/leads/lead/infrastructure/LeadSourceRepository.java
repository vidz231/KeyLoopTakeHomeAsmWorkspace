package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.LeadSource;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeadSourceRepository extends JpaRepository<LeadSource, UUID> {

    Optional<LeadSource> findByCodeAndActiveTrue(String code);

    List<LeadSource> findByActiveTrueOrderByNameAsc();
}
