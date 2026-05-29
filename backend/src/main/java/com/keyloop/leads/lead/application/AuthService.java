package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.AuthContracts.LoginCommand;
import com.keyloop.leads.lead.application.contract.LeadContracts.CurrentUserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    CurrentUserResponse login(LoginCommand command, HttpServletRequest request, HttpServletResponse response);

    void logout(HttpServletRequest request, HttpServletResponse response);
}
