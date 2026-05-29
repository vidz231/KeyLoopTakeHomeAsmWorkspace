package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import org.springframework.security.core.Authentication;

public interface AuthenticatedUserService {

    AppUser currentUser(Authentication authentication);
}
