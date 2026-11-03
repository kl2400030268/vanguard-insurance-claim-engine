package com.klu.insurance.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Insurance {

    @Id
    private Long id;

    private String policyNumber;
    private String customerName;
    private String insuranceType;
    private double premium;
    private String status;
    private double coverageLimit;
    private double deductible;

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

    public double getPremium() {
        return premium;
    }

    public void setPremium(double premium) {
        this.premium = premium;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public double getCoverageLimit() {
        return coverageLimit;
    }

    public void setCoverageLimit(double coverageLimit) {
        this.coverageLimit = coverageLimit;
    }

    public double getDeductible() {
        return deductible;
    }

    public void setDeductible(double deductible) {
        this.deductible = deductible;
    }
}