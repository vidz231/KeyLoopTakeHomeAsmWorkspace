package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.Customer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findFirstByDealershipIdAndEmailIgnoreCase(UUID dealershipId, String email);
}
