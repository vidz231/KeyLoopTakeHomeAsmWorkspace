package com.keyloop.leads.lead.application.contract;

public final class AuthContracts {

    private AuthContracts() {
    }

    public record LoginCommand(String email, String password) {
    }

    public record CsrfTokenResponse(String headerName, String parameterName, String token) {
    }
}
