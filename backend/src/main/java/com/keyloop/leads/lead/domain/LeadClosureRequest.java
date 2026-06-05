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
@Table(name = "lead_closure_requests")
public class LeadClosureRequest extends AuditedEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @Enumerated(EnumType.STRING)
    @Column(name = "requested_status", nullable = false, length = 40)
    private LeadStatus requestedStatus;

    @Column(nullable = false, length = 2000)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by_user_id", nullable = false)
    private AppUser requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LeadClosureRequestStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private AppUser reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewer_note", length = 2000)
    private String reviewerNote;

    protected LeadClosureRequest() {
    }

    public LeadClosureRequest(Lead lead, AppUser requestedBy, LeadStatus requestedStatus, String reason) {
        if (!isClosedStatus(requestedStatus)) {
            throw new IllegalArgumentException("Closure request status must be CLOSED_WON or CLOSED_LOST");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Closure request reason is required");
        }
        this.id = UUID.randomUUID();
        this.lead = lead;
        this.requestedBy = requestedBy;
        this.requestedStatus = requestedStatus;
        this.reason = reason.trim();
        this.status = LeadClosureRequestStatus.PENDING;
    }

    public void approve(AppUser reviewedBy, String reviewerNote, Instant reviewedAt) {
        review(LeadClosureRequestStatus.APPROVED, reviewedBy, reviewerNote, reviewedAt);
    }

    public void reject(AppUser reviewedBy, String reviewerNote, Instant reviewedAt) {
        review(LeadClosureRequestStatus.REJECTED, reviewedBy, reviewerNote, reviewedAt);
    }

    private void review(
        LeadClosureRequestStatus status,
        AppUser reviewedBy,
        String reviewerNote,
        Instant reviewedAt
    ) {
        if (this.status != LeadClosureRequestStatus.PENDING) {
            throw new IllegalStateException("Closure request is already reviewed");
        }
        this.status = status;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt == null ? Instant.now() : reviewedAt;
        this.reviewerNote = reviewerNote == null || reviewerNote.isBlank() ? null : reviewerNote.trim();
        touch();
    }

    private boolean isClosedStatus(LeadStatus status) {
        return status == LeadStatus.CLOSED_WON || status == LeadStatus.CLOSED_LOST;
    }

    public UUID getId() {
        return id;
    }

    public Lead getLead() {
        return lead;
    }

    public LeadStatus getRequestedStatus() {
        return requestedStatus;
    }

    public String getReason() {
        return reason;
    }

    public AppUser getRequestedBy() {
        return requestedBy;
    }

    public LeadClosureRequestStatus getStatus() {
        return status;
    }

    public AppUser getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewerNote() {
        return reviewerNote;
    }
}
