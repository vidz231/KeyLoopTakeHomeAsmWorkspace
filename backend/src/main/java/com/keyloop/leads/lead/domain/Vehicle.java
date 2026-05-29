package com.keyloop.leads.lead.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
public class Vehicle extends AuditedEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dealership_id", nullable = false)
    private Dealership dealership;

    @Column(length = 17)
    private String vin;

    @Column(nullable = false, length = 80)
    private String make;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "model_year")
    private Integer modelYear;

    @Column(name = "registration_number", length = 40)
    private String registrationNumber;

    protected Vehicle() {
    }

    public Vehicle(
        Dealership dealership,
        String vin,
        String make,
        String model,
        Integer modelYear,
        String registrationNumber
    ) {
        this.id = UUID.randomUUID();
        this.dealership = dealership;
        this.vin = normalizeVin(vin);
        this.make = make;
        this.model = model;
        this.modelYear = modelYear;
        this.registrationNumber = normalizeBlank(registrationNumber);
    }

    public UUID getId() {
        return id;
    }

    public Dealership getDealership() {
        return dealership;
    }

    public String getVin() {
        return vin;
    }

    public String getMake() {
        return make;
    }

    public String getModel() {
        return model;
    }

    public Integer getModelYear() {
        return modelYear;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    private String normalizeVin(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeBlank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
