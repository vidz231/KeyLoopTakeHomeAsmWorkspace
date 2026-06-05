package com.keyloop.leads.lead.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "notifications")
public class LeadNotification {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_user_id", nullable = false)
    private AppUser recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false)
    private Lead lead;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_user_id", nullable = false)
    private AppUser actor;

    @Column(nullable = false, length = 80)
    private String type;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload = new LinkedHashMap<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    protected LeadNotification() {
    }

    public LeadNotification(
        AppUser recipient,
        Lead lead,
        AppUser actor,
        String type,
        Map<String, Object> payload,
        Instant createdAt
    ) {
        this.id = UUID.randomUUID();
        this.recipient = recipient;
        this.lead = lead;
        this.actor = actor;
        this.type = type;
        this.payload = new LinkedHashMap<>(payload);
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public void markRead(Instant readAt, Duration retention) {
        if (this.readAt != null) {
            return;
        }
        this.readAt = readAt == null ? Instant.now() : readAt;
        this.expiresAt = this.readAt.plus(retention);
    }

    public UUID getId() {
        return id;
    }

    public AppUser getRecipient() {
        return recipient;
    }

    public Lead getLead() {
        return lead;
    }

    public AppUser getActor() {
        return actor;
    }

    public String getType() {
        return type;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
