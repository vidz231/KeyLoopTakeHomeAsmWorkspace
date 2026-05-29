package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByIdAndActiveTrue(UUID id);

    Optional<AppUser> findByIdAndDealershipIdAndActiveTrue(UUID id, UUID dealershipId);
}
