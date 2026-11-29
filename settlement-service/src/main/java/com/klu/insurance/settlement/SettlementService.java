package com.klu.insurance.settlement;

import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class SettlementService {
    private final SettlementRepository repository;

    public SettlementService(SettlementRepository repository) {
        this.repository = repository;
    }

    public Settlement createOrGet(Settlement settlement) {
        Optional<Settlement> existing = repository.findByClaimId(settlement.getClaimId());
        if (existing.isPresent()) return existing.get();

        double payout = Math.max(0,
                Math.min(settlement.getClaimAmount(), settlement.getCoverageLimit()) - settlement.getDeductible());
        settlement.setPayoutAmount(payout);
        settlement.setStatus("PAID");
        try {
            return repository.saveAndFlush(settlement);
        } catch (DataIntegrityViolationException duplicateClaim) {
            // A concurrent request may have inserted the unique claim ID after the initial lookup.
            return repository.findByClaimId(settlement.getClaimId()).orElseThrow(() -> duplicateClaim);
        }
    }

    public Optional<Settlement> findByClaimId(Long claimId) {
        return repository.findByClaimId(claimId);
    }
}
