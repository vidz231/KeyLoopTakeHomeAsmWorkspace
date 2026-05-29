package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.LeadSourcePort;
import com.keyloop.leads.lead.domain.LeadSource;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class JpaLeadSourceAdapter implements LeadSourcePort {

    private final LeadSourceRepository repository;

    public JpaLeadSourceAdapter(LeadSourceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<LeadSource> findActiveByCode(String code) {
        return repository.findByCodeAndActiveTrue(code);
    }

    @Override
    public List<LeadSource> findAllActive() {
        return repository.findByActiveTrueOrderByNameAsc();
    }
}
