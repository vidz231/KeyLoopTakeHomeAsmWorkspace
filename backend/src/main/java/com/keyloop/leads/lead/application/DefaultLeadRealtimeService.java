package com.keyloop.leads.lead.application;

import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangedEvent;
import com.keyloop.leads.lead.application.contract.LeadRealtimeContracts.LeadChangeType;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventPublication;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSink;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscriber;
import com.keyloop.leads.lead.application.port.OnlineLeadEventPort.LeadEventSubscription;
import com.keyloop.leads.lead.domain.AppUser;
import com.keyloop.leads.lead.domain.Lead;
import com.keyloop.leads.lead.domain.LeadAssignment;
import com.keyloop.leads.lead.domain.LeadStatus;
import com.keyloop.leads.lead.domain.UserRole;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DefaultLeadRealtimeService implements LeadRealtimeService {

    private final AuthenticatedUserService authenticatedUserService;
    private final LeadAccessPolicy leadAccessPolicy;
    private final OnlineLeadEventPort onlineLeadEventPort;

    public DefaultLeadRealtimeService(
        AuthenticatedUserService authenticatedUserService,
        LeadAccessPolicy leadAccessPolicy,
        OnlineLeadEventPort onlineLeadEventPort
    ) {
        this.authenticatedUserService = authenticatedUserService;
        this.leadAccessPolicy = leadAccessPolicy;
        this.onlineLeadEventPort = onlineLeadEventPort;
    }

    @Override
    @Transactional(readOnly = true)
    public LeadEventSubscription subscribe(Authentication authentication, LeadEventSink sink) {
        AppUser user = authenticatedUserService.currentUser(authentication);
        if (!leadAccessPolicy.canReadInbox(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        UUID userId = user.getId();
        UUID dealershipId = user.getDealership().getId();
        UserRole role = user.getRole();

        return onlineLeadEventPort.subscribe(new LeadEventSubscriber(
            UUID.randomUUID(),
            userId,
            dealershipId,
            role,
            sink
        ));
    }

    @Override
    public void publishLeadCreated(Lead lead) {
        publishAfterCommit(publication(lead, Set.of(), LeadChangeType.CREATED, null));
    }

    @Override
    public void publishStatusChanged(Lead lead, LeadStatus previousStatus, LeadStatus newStatus) {
        if (previousStatus == newStatus) {
            return;
        }
        publishAfterCommit(publication(lead, activeSalesUserIds(lead), LeadChangeType.STATUS_CHANGED, newStatus));
    }

    @Override
    public void publishAssignmentChanged(Lead lead, UUID previousAssigneeId, UUID newAssigneeId) {
        Set<UUID> salesUserIds = Stream.of(previousAssigneeId, newAssigneeId)
            .filter(Objects::nonNull)
            .collect(Collectors.toUnmodifiableSet());
        publishAfterCommit(publication(lead, salesUserIds, LeadChangeType.ASSIGNMENT_CHANGED, null));
    }

    @Override
    public void publishActivityLogged(Lead lead) {
        publishAfterCommit(publication(lead, activeSalesUserIds(lead), LeadChangeType.ACTIVITY_LOGGED, null));
    }

    @Override
    public void publishClosureRequested(Lead lead) {
        publishAfterCommit(publication(lead, activeSalesUserIds(lead), LeadChangeType.CLOSURE_REQUESTED, null));
    }

    @Override
    public void publishClosureRequestDecided(Lead lead) {
        publishAfterCommit(publication(lead, activeSalesUserIds(lead), LeadChangeType.CLOSURE_REQUEST_DECIDED, null));
    }

    private LeadEventPublication publication(
        Lead lead,
        Set<UUID> salesUserIds,
        LeadChangeType changeType,
        LeadStatus status
    ) {
        return new LeadEventPublication(
            lead.getDealership().getId(),
            salesUserIds,
            new LeadChangedEvent(
                UUID.randomUUID(),
                lead.getId(),
                changeType,
                Instant.now(),
                status
            )
        );
    }

    private Set<UUID> activeSalesUserIds(Lead lead) {
        return lead.getAssignments().stream()
            .filter(assignment -> assignment.getEndedAt() == null)
            .map(LeadAssignment::getAssignedTo)
            .map(AppUser::getId)
            .collect(Collectors.toUnmodifiableSet());
    }

    private void publishAfterCommit(LeadEventPublication publication) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            onlineLeadEventPort.publish(publication);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                onlineLeadEventPort.publish(publication);
            }
        });
    }
}
