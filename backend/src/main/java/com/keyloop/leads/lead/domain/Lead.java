package com.keyloop.leads.lead.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "leads")
public class Lead extends AuditedEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dealership_id", nullable = false)
    private Dealership dealership;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private LeadSource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LeadStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private LeadPriority priority;

    @Column(name = "inquiry_message", length = 2000)
    private String inquiryMessage;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @OneToMany(mappedBy = "lead", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<LeadAssignment> assignments = new ArrayList<>();

    @OneToMany(mappedBy = "lead", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<LeadActivity> activities = new ArrayList<>();

    @OneToMany(mappedBy = "lead", cascade = CascadeType.ALL, orphanRemoval = false)
    private List<LeadFollowUp> followUps = new ArrayList<>();

    protected Lead() {
    }

    public Lead(
        Dealership dealership,
        Customer customer,
        Vehicle vehicle,
        LeadSource source,
        Campaign campaign,
        LeadPriority priority,
        String inquiryMessage,
        Instant receivedAt
    ) {
        this.id = UUID.randomUUID();
        this.dealership = dealership;
        this.customer = customer;
        this.vehicle = vehicle;
        this.source = source;
        this.campaign = campaign;
        this.status = LeadStatus.NEW;
        this.priority = priority == null ? LeadPriority.NORMAL : priority;
        this.inquiryMessage = inquiryMessage;
        this.receivedAt = receivedAt == null ? Instant.now() : receivedAt;
    }

    public void updateStatus(LeadStatus status) {
        this.status = status;
        touch();
    }

    public void touchLead() {
        touch();
    }

    public UUID getId() {
        return id;
    }

    public Dealership getDealership() {
        return dealership;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LeadSource getSource() {
        return source;
    }

    public Campaign getCampaign() {
        return campaign;
    }

    public LeadStatus getStatus() {
        return status;
    }

    public LeadPriority getPriority() {
        return priority;
    }

    public String getInquiryMessage() {
        return inquiryMessage;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public List<LeadAssignment> getAssignments() {
        return assignments;
    }

    public List<LeadActivity> getActivities() {
        return activities;
    }

    public List<LeadFollowUp> getFollowUps() {
        return followUps;
    }
}
