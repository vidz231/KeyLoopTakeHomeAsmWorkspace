package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.VehiclePort;
import com.keyloop.leads.lead.domain.Vehicle;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaVehicleAdapter implements VehiclePort {

    private final VehicleRepository repository;

    public JpaVehicleAdapter(VehicleRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Vehicle> findByDealershipAndVin(UUID dealershipId, String vin) {
        return repository.findFirstByDealershipIdAndVinIgnoreCase(dealershipId, vin);
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        return repository.save(vehicle);
    }
}
