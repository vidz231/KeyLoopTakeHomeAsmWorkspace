package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.Vehicle;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    Optional<Vehicle> findFirstByDealershipIdAndVinIgnoreCase(UUID dealershipId, String vin);
}
