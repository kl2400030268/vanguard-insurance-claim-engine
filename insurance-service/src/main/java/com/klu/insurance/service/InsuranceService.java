package com.klu.insurance.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.klu.insurance.model.Insurance;
import com.klu.insurance.repository.InsuranceRepository;

@Service
public class InsuranceService {

    private final InsuranceRepository insuranceRepository;

    public InsuranceService(InsuranceRepository insuranceRepository) {
        this.insuranceRepository = insuranceRepository;
    }

    public List<Insurance> getAllInsurance() {
        return insuranceRepository.findAll();
    }

    public Insurance getInsuranceById(Long id) {
        return insuranceRepository.findById(id).orElse(null);
    }

    public Insurance saveInsurance(Insurance insurance) {
        return insuranceRepository.save(insurance);
    }

    public Insurance updateInsurance(Long id, Insurance insurance) {

        Insurance existing = insuranceRepository.findById(id).orElse(null);

        if (existing != null) {
            existing.setPolicyNumber(insurance.getPolicyNumber());
            existing.setCustomerName(insurance.getCustomerName());
            existing.setInsuranceType(insurance.getInsuranceType());
            existing.setPremium(insurance.getPremium());
            existing.setStatus(insurance.getStatus());
            existing.setCoverageLimit(insurance.getCoverageLimit());
            existing.setDeductible(insurance.getDeductible());

            return insuranceRepository.save(existing);
        }

        return null;
    }

    public boolean deleteInsurance(Long id) {
        if (!insuranceRepository.existsById(id)) return false;
        insuranceRepository.deleteById(id);
        return true;
    }
}
