package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.api.LeadApiDtos.ApiEnvelope;
import com.keyloop.leads.lead.api.UserApiDtos.CreateStaffUserRequest;
import com.keyloop.leads.lead.application.UserManagementService;
import com.keyloop.leads.lead.application.contract.UserManagementContracts.CreateStaffUserCommand;
import com.keyloop.leads.lead.application.contract.UserManagementContracts.StaffUserResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @PostMapping
    public ApiEnvelope<StaffUserResponse> createStaffUser(
        Authentication authentication,
        @Valid @RequestBody CreateStaffUserRequest request
    ) {
        return ApiEnvelope.ok(userManagementService.createStaffUser(
            authentication,
            new CreateStaffUserCommand(
                request.email(),
                request.displayName(),
                request.role(),
                request.password(),
                request.passwordConfirmation()
            )
        ));
    }
}
