package com.keyloop.leads.lead.application.port;

import com.keyloop.leads.lead.domain.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppUserPort {

    Optional<AppUser> findActiveById(UUID userId);

    Optional<AppUser> findActiveByIdAndDealership(UUID userId, UUID dealershipId);

    Optional<AppUser> findActiveByEmail(String email);

    boolean existsByEmail(String email);

    AppUser save(AppUser user);

    List<AppUser> findActiveSalesByDealership(UUID dealershipId);

    List<AppUser> findActiveStaffByDealership(UUID dealershipId);
}
