package com.klu.insurance.settlement;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    Optional<Settlement> findByClaimId(Long claimId);
    long countByClaimId(Long claimId);
}
