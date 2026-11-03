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
    public Insurance getInsuranceById(@PathVariable Long id) {
        return insuranceService.getInsuranceById(id);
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
    public Insurance saveInsurance(@RequestBody Insurance insurance) {
        return insuranceService.saveInsurance(insurance);
    }

    @PutMapping("/{id}")
    public Insurance updateInsurance(
            @PathVariable Long id,
            @RequestBody Insurance insurance) {
        return insuranceService.updateInsurance(id, insurance);
    }

    @DeleteMapping("/{id}")
    public void deleteInsurance(@PathVariable Long id) {
        insuranceService.deleteInsurance(id);
    }
}