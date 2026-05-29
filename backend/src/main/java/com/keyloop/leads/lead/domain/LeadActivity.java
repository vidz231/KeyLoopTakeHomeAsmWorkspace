package com.keyloop.leads.lead.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lead_activities")
public class LeadActivity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_user_id", nullable = false)
    private AppUser actor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LeadActivityType type;

    @Column(nullable = false, length = 220)
    private String summary;

    @Column(length = 2000)
    private String notes;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "next_follow_up_at")
    private Instant nextFollowUpAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected LeadActivity() {
    }

    public LeadActivity(
        Lead lead,
        AppUser actor,
        LeadActivityType type,
        String summary,
        String notes,
        Instant occurredAt,
        Instant nextFollowUpAt
    ) {
        this.id = UUID.randomUUID();
        this.lead = lead;
        this.actor = actor;
        this.type = type;
        this.summary = summary;
        this.notes = notes;
        this.occurredAt = occurredAt == null ? Instant.now() : occurredAt;
        this.nextFollowUpAt = nextFollowUpAt;
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Lead getLead() {
        return lead;
    }

    public AppUser getActor() {
        return actor;
    }

    public LeadActivityType getType() {
        return type;
    }

    public String getSummary() {
        return summary;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getNextFollowUpAt() {
        return nextFollowUpAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
