package com.keyloop.leads.shared.security;

import com.keyloop.leads.lead.application.port.AppUserPort;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.UserRole;
import java.util.Locale;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CrmUserDetailsService implements UserDetailsService {

    private final AppUserPort appUserPort;

    public CrmUserDetailsService(AppUserPort appUserPort) {
        this.appUserPort = appUserPort;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AppUser user = appUserPort.findActiveByEmail(email.trim().toLowerCase(Locale.ROOT))
            .filter(candidate -> candidate.getRole() != UserRole.WEBSITE_INTEGRATION)
            .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return User.withUsername(user.getId().toString())
            .password(user.getPasswordHash())
            .authorities("ROLE_" + user.getRole().name())
            .build();
    }
}
