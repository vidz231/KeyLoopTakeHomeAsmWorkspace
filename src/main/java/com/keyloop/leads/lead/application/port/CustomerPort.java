package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.Customer;
import java.util.Optional;
import java.util.UUID;

public interface CustomerPort {

    Optional<Customer> findByDealershipAndEmail(UUID dealershipId, String email);

    Customer save(Customer customer);
}
