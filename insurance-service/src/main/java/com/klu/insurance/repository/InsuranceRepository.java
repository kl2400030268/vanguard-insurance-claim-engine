package com.klu.insurance.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.insurance.model.Insurance;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {

}