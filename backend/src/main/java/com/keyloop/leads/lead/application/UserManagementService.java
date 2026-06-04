package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.UserManagementContracts.CreateStaffUserCommand;
import com.keyloop.leads.lead.application.contract.UserManagementContracts.StaffUserResponse;
import org.springframework.security.core.Authentication;

public interface UserManagementService {

    StaffUserResponse createStaffUser(Authentication authentication, CreateStaffUserCommand command);
}
