package com.keyloop.leads.lead.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lead_follow_ups")
public class LeadFollowUp extends AuditedEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_from_activity_id")
    private LeadActivity createdFromActivity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completion_activity_id")
    private LeadActivity completionActivity;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LeadFollowUpStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completed_by_user_id")
    private AppUser completedBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected LeadFollowUp() {
    }

    public LeadFollowUp(Lead lead, LeadActivity createdFromActivity, Instant dueAt) {
        this.id = UUID.randomUUID();
        this.lead = lead;
        this.createdFromActivity = createdFromActivity;
        this.dueAt = dueAt;
        this.status = LeadFollowUpStatus.OPEN;
    }

    public void complete(AppUser completedBy, LeadActivity completionActivity, Instant completedAt) {
        this.completedBy = completedBy;
        this.completionActivity = completionActivity;
        this.completedAt = completedAt == null ? Instant.now() : completedAt;
        this.status = LeadFollowUpStatus.COMPLETED;
        touch();
    }

    public UUID getId() {
        return id;
    }

    public Lead getLead() {
        return lead;
    }

    public LeadActivity getCreatedFromActivity() {
        return createdFromActivity;
    }

    public LeadActivity getCompletionActivity() {
        return completionActivity;
    }

    public Instant getDueAt() {
        return dueAt;
    }

    public LeadFollowUpStatus getStatus() {
        return status;
    }

    public AppUser getCompletedBy() {
        return completedBy;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
