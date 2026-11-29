package com.klu.insurance.claim;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
    List<Claim> findAllByOwnerSubjectOrderByIdDesc(String ownerSubject);
    Optional<Claim> findByIdAndOwnerSubject(Long id, String ownerSubject);
}
