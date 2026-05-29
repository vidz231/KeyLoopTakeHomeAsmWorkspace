package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.Vehicle;
import java.util.Optional;
import java.util.UUID;

public interface VehiclePort {

    Optional<Vehicle> findByDealershipAndVin(UUID dealershipId, String vin);

    Vehicle save(Vehicle vehicle);
}
