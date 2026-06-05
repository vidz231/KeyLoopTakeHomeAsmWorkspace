package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByIdAndActiveTrue(UUID id);

    Optional<AppUser> findByIdAndDealershipIdAndActiveTrue(UUID id, UUID dealershipId);

    Optional<AppUser> findByEmailIgnoreCaseAndActiveTrue(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<AppUser> findByDealershipIdAndRoleAndActiveTrueOrderByDisplayNameAsc(UUID dealershipId, UserRole role);

    List<AppUser> findByDealershipIdAndRoleInAndActiveTrueOrderByDisplayNameAsc(UUID dealershipId, List<UserRole> roles);
}
