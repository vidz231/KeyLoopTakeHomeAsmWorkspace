package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.CustomerPort;
import com.keyloop.leads.lead.domain.Customer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaCustomerAdapter implements CustomerPort {

    private final CustomerRepository repository;

    public JpaCustomerAdapter(CustomerRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Customer> findByDealershipAndEmail(UUID dealershipId, String email) {
        return repository.findFirstByDealershipIdAndEmailIgnoreCase(dealershipId, email);
    }

    @Override
    public Customer save(Customer customer) {
        return repository.save(customer);
    }
}
