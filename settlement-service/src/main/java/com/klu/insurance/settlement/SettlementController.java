package com.klu.insurance.settlement;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/settlements")
public class SettlementController {
    private final SettlementRepository repository;
    public SettlementController(SettlementRepository repository) { this.repository = repository; }

    @PostMapping
    public Settlement create(@RequestBody Settlement settlement) {
        double payout = Math.max(0, Math.min(settlement.getClaimAmount(), settlement.getCoverageLimit()) - settlement.getDeductible());
        settlement.setPayoutAmount(payout);
        settlement.setStatus("PAID");
        return repository.save(settlement);
    }

    @GetMapping("/{claimId}")
    public ResponseEntity<?> getByClaim(@PathVariable Long claimId) {
        return repository.findByClaimId(claimId).<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
