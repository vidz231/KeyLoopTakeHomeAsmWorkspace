package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;

public interface LeadAccessPolicy {

    boolean canReadInbox(AppUser user);

    boolean canCreateLead(AppUser user);

    boolean canReadLead(AppUser user, Lead lead);

    boolean canLogActivity(AppUser user, Lead lead);

    boolean canAssignLead(AppUser user, Lead lead);

    boolean canUpdateStatus(AppUser user, Lead lead);

    boolean canRequestClosure(AppUser user, Lead lead);

    boolean canReviewClosure(AppUser user, Lead lead);
}
