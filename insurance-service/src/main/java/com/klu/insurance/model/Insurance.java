package com.klu.insurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
public class Insurance {

    @Id
    @NotNull
    @Positive
    private Long id;

    @NotBlank
    private String policyNumber;
    @NotBlank
    private String customerName;
    @NotBlank
    private String insuranceType;
    @NotNull @Positive
    private Double premium;
    @NotBlank
    private String status;
    @NotNull @Positive
    private Double coverageLimit;
    @NotNull @PositiveOrZero
    private Double deductible;

    public Insurance() {
    }

    public Insurance(Long id, String policyNumber, String customerName,
                     String insuranceType, double premium, String status) {
        this.id = id;
        this.policyNumber = policyNumber;
        this.customerName = customerName;
        this.insuranceType = insuranceType;
        this.premium = premium;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getInsuranceType() {
        return insuranceType;
    }

    public void setInsuranceType(String insuranceType) {
        this.insuranceType = insuranceType;
    }

    public Double getPremium() {
        return premium;
    }

    public void setPremium(Double premium) {
        this.premium = premium;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getCoverageLimit() {
        return coverageLimit;
    }

    public void setCoverageLimit(Double coverageLimit) {
        this.coverageLimit = coverageLimit;
    }

    public Double getDeductible() {
        return deductible;
    }

    public void setDeductible(Double deductible) {
        this.deductible = deductible;
    }
}
