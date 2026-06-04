package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UserApiDtos {

    private UserApiDtos() {
    }

    public record CreateStaffUserRequest(
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(max = 160) String displayName,
        @NotNull UserRole role,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(min = 8, max = 100) String passwordConfirmation
    ) {
    }
}
