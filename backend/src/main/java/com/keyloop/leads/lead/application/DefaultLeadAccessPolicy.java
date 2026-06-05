package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.UserRole;
import org.springframework.stereotype.Component;

@Component
public class DefaultLeadAccessPolicy implements LeadAccessPolicy {

    @Override
    public boolean canReadInbox(AppUser user) {
        return user.getRole() == UserRole.SALES || user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN;
    }

    @Override
    public boolean canCreateLead(AppUser user) {
        return user.getRole() == UserRole.WEBSITE_INTEGRATION || user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN;
    }

    @Override
    public boolean canReadLead(AppUser user, Lead lead) {
        if (!sameDealership(user, lead)) {
            return false;
        }
        return switch (user.getRole()) {
            case ADMIN, MANAGER -> true;
            case SALES -> isActivelyAssigned(user, lead);
            case WEBSITE_INTEGRATION -> false;
        };
    }

    @Override
    public boolean canLogActivity(AppUser user, Lead lead) {
        return canReadLead(user, lead) && user.getRole() != UserRole.WEBSITE_INTEGRATION;
    }

    @Override
    public boolean canAssignLead(AppUser user, Lead lead) {
        return sameDealership(user, lead) && (user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN);
    }

    @Override
    public boolean canUpdateStatus(AppUser user, Lead lead) {
        return sameDealership(user, lead) && (user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN);
    }

    @Override
    public boolean canRequestClosure(AppUser user, Lead lead) {
        return sameDealership(user, lead) && user.getRole() == UserRole.SALES && isActivelyAssigned(user, lead);
    }

    @Override
    public boolean canReviewClosure(AppUser user, Lead lead) {
        return sameDealership(user, lead) && (user.getRole() == UserRole.MANAGER || user.getRole() == UserRole.ADMIN);
    }

    private boolean sameDealership(AppUser user, Lead lead) {
        return user.getDealership().getId().equals(lead.getDealership().getId());
    }

    private boolean isActivelyAssigned(AppUser user, Lead lead) {
        return lead.getAssignments().stream()
            .anyMatch(assignment -> assignment.getEndedAt() == null && assignment.getAssignedTo().getId().equals(user.getId()));
    }
}
