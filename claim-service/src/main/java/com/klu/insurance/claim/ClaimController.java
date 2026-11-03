package com.klu.insurance.claim;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Qualifier;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/claims")
public class ClaimController {
    private final ClaimRepository repository;
    private final RestClient client;
    private final HttpServletRequest request;

    public ClaimController(ClaimRepository repository, @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder, HttpServletRequest request) {
        this.repository = repository;
        this.client = builder.build();
        this.request = request;
    }

    @PostMapping
    public Claim submit(@RequestBody Claim claim) {
        claim.setStatus("SUBMITTED");
        claim.setReason(null);
        return repository.save(claim);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Claim> get(@PathVariable Long id) {
        return repository.findById(id).map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<?> process(@PathVariable Long id) {
        Claim claim = repository.findById(id).orElse(null);
        if (claim == null) return ResponseEntity.notFound().build();
        try {
            Map<?, ?> coverage = client.get()
                    .uri("http://INSURANCE-SERVICE/insurance/{id}/coverage", claim.getPolicyId())
                    .header("Authorization", request.getHeader("Authorization"))
                    .retrieve().body(Map.class);
            if (!Boolean.TRUE.equals(coverage.get("exists"))) return reject(claim, "Policy does not exist");
            if (!Boolean.TRUE.equals(coverage.get("active"))) return reject(claim, "Policy is not active");
            String policyType = String.valueOf(coverage.get("policyType"));
            if (!claim.getClaimType().equalsIgnoreCase(policyType)) return reject(claim, "Claim type is not covered by policy");
            double limit = ((Number) coverage.get("coverageLimit")).doubleValue();
            if (claim.getClaimAmount() > limit) return reject(claim, "Claim amount exceeds coverage limit");

            Map<?, ?> settlement = client.post().uri("http://SETTLEMENT-SERVICE/settlements")
                    .header("Authorization", request.getHeader("Authorization"))
                    .body(Map.of("claimId", claim.getId(), "claimAmount", claim.getClaimAmount(),
                            "deductible", ((Number) coverage.get("deductible")).doubleValue(), "coverageLimit", limit))
                    .retrieve().body(Map.class);
            claim.setStatus("APPROVED");
            claim.setReason("Policy coverage validated");
            claim.setSettlementId(((Number) settlement.get("id")).longValue());
            claim.setPayoutAmount(((Number) settlement.get("payoutAmount")).doubleValue());
            return ResponseEntity.ok(repository.save(claim));
        } catch (RuntimeException exception) {
            return reject(claim, "Unable to complete verification: " + exception.getMessage());
        }
    }

    private ResponseEntity<Claim> reject(Claim claim, String reason) {
        claim.setStatus("REJECTED");
        claim.setReason(reason);
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(repository.save(claim));
    }
}
