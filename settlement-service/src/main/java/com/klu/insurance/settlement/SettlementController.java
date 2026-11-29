package com.klu.insurance.settlement;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/settlements")
public class SettlementController {
    private final SettlementService service;
    public SettlementController(SettlementService service) { this.service = service; }

    @PostMapping
    public Settlement create(@Valid @RequestBody Settlement settlement) {
        return service.createOrGet(settlement);
    }

    @GetMapping("/{claimId}")
    public ResponseEntity<?> getByClaim(@PathVariable Long claimId) {
        return service.findByClaimId(claimId).<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
