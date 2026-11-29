package com.klu.insurance.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;

import com.klu.insurance.model.Insurance;
import com.klu.insurance.service.InsuranceService;

@RestController
@RequestMapping("/insurance")
public class InsuranceController {

    private final InsuranceService insuranceService;

    public InsuranceController(InsuranceService insuranceService) {
        this.insuranceService = insuranceService;
    }

    @GetMapping
    public List<Insurance> getAllInsurance() {
        return insuranceService.getAllInsurance();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Insurance> getInsuranceById(@PathVariable Long id) {
        Insurance policy = insuranceService.getInsuranceById(id);
        return policy == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(policy);
    }

    @GetMapping("/{id}/coverage")
    public Object getCoverage(@PathVariable Long id) {
        Insurance policy = insuranceService.getInsuranceById(id);
        if (policy == null) {
            return java.util.Map.of("exists", false, "active", false);
        }
        return java.util.Map.of(
                "exists", true,
                "active", "ACTIVE".equalsIgnoreCase(policy.getStatus()),
                "policyType", policy.getInsuranceType(),
                "coverageLimit", policy.getCoverageLimit(),
                "deductible", policy.getDeductible());
    }

    @PostMapping
    public ResponseEntity<Insurance> saveInsurance(@Valid @RequestBody Insurance insurance) {
        return ResponseEntity.status(HttpStatus.CREATED).body(insuranceService.saveInsurance(insurance));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Insurance> updateInsurance(
            @PathVariable Long id,
            @Valid @RequestBody Insurance insurance) {
        Insurance updated = insuranceService.updateInsurance(id, insurance);
        return updated == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInsurance(@PathVariable Long id) {
        if (!insuranceService.deleteInsurance(id)) return ResponseEntity.notFound().build();
        return ResponseEntity.noContent().build();
    }
}
