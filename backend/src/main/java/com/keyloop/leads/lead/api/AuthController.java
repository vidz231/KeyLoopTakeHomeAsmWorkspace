package com.keyloop.leads.lead.api;

import com.keyloop.leads.lead.api.AuthApiDtos.LoginRequest;
import com.keyloop.leads.lead.api.LeadApiDtos.ApiEnvelope;
import com.keyloop.leads.lead.application.AuthService;
import com.keyloop.leads.lead.application.contract.AuthContracts.CsrfTokenResponse;
import com.keyloop.leads.lead.application.contract.AuthContracts.LoginCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    public ApiEnvelope<CsrfTokenResponse> csrf(CsrfToken csrfToken) {
        return ApiEnvelope.ok(new CsrfTokenResponse(
            csrfToken.getHeaderName(),
            csrfToken.getParameterName(),
            csrfToken.getToken()
        ));
    }

    @PostMapping("/login")
    public ApiEnvelope<CurrentUserResponse> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        return ApiEnvelope.ok(authService.login(
            new LoginCommand(request.email(), request.password()),
            httpRequest,
            httpResponse
        ));
    }

    @PostMapping("/logout")
    public ApiEnvelope<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        authService.logout(request, response);
        return ApiEnvelope.ok(null);
    }
}
