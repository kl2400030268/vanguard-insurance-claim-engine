package com.klu.insurance.settlement;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@Entity
public class Settlement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull @Positive
    @Column(name = "claim_id", nullable = false, unique = true)
    private Long claimId;
    @Positive
    private double claimAmount;
    @PositiveOrZero
    private double deductible;
    @Positive
    private double coverageLimit;
    private double payoutAmount;
    private String status;

    public Settlement() { }
    public Long getId() { return id; }
    public Long getClaimId() { return claimId; }
    public void setClaimId(Long claimId) { this.claimId = claimId; }
    public double getClaimAmount() { return claimAmount; }
    public void setClaimAmount(double claimAmount) { this.claimAmount = claimAmount; }
    public double getDeductible() { return deductible; }
    public void setDeductible(double deductible) { this.deductible = deductible; }
    public double getCoverageLimit() { return coverageLimit; }
    public void setCoverageLimit(double coverageLimit) { this.coverageLimit = coverageLimit; }
    public double getPayoutAmount() { return payoutAmount; }
    public void setPayoutAmount(double payoutAmount) { this.payoutAmount = payoutAmount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
