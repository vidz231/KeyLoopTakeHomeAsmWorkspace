package com.keyloop.leads.lead.infrastructure;

import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JpaAppUserAdapter implements AppUserPort {

    private final AppUserRepository repository;

    public JpaAppUserAdapter(AppUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<AppUser> findActiveById(UUID userId) {
        return repository.findByIdAndActiveTrue(userId);
    }

    @Override
    public Optional<AppUser> findActiveByIdAndDealership(UUID userId, UUID dealershipId) {
        return repository.findByIdAndDealershipIdAndActiveTrue(userId, dealershipId);
    }

    @Override
    public Optional<AppUser> findActiveByEmail(String email) {
        return repository.findByEmailIgnoreCaseAndActiveTrue(email);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmailIgnoreCase(email);
    }

    @Override
    public AppUser save(AppUser user) {
        return repository.save(user);
    }

    @Override
    public List<AppUser> findActiveSalesByDealership(UUID dealershipId) {
        return repository.findByDealershipIdAndRoleAndActiveTrueOrderByDisplayNameAsc(dealershipId, UserRole.SALES);
    }

    @Override
    public List<AppUser> findActiveStaffByDealership(UUID dealershipId) {
        return repository.findByDealershipIdAndRoleInAndActiveTrueOrderByDisplayNameAsc(
            dealershipId,
            List.of(UserRole.SALES, UserRole.MANAGER, UserRole.ADMIN)
        );
    }
}
