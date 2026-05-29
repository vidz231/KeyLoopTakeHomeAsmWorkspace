package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.LeadSource;
import java.util.List;
import java.util.Optional;

public interface LeadSourcePort {

    Optional<LeadSource> findActiveByCode(String code);

    List<LeadSource> findAllActive();
}
