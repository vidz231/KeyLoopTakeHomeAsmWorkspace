package com.keyloop.leads.lead.application.contract;

import com.keyloop.leads.lead.domain.UserRole;
import java.util.UUID;

public final class UserManagementContracts {

    private UserManagementContracts() {
    }

    public record CreateStaffUserCommand(
        String email,
        String displayName,
        UserRole role,
        String password,
        String passwordConfirmation
    ) {
    }

    public record StaffUserResponse(
        UUID id,
        String displayName,
        String email,
        UserRole role
    ) {
    }
}
