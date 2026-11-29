package com.klu.insurance.settlement;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class SettlementControllerTests {
    @Mock SettlementService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new SettlementController(service))
                .setControllerAdvice(new ApiExceptionHandler()).setValidator(validator).build();
    }

    @Test
    void createsSettlementWithCappedPayoutAfterDeductible() throws Exception {
        Settlement settlement = settlement(11L);
        settlement.setPayoutAmount(700);
        settlement.setStatus("PAID");
        when(service.createOrGet(org.mockito.ArgumentMatchers.any(Settlement.class))).thenReturn(settlement);
        mvc.perform(post("/settlements").contentType("application/json")
                        .content("{\"claimId\":11,\"claimAmount\":900,\"deductible\":100,\"coverageLimit\":800}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payoutAmount").value(700.0))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void rejectsSettlementWithMissingClaimId() throws Exception {
        mvc.perform(post("/settlements").contentType("application/json")
                        .content("{\"claimAmount\":900,\"deductible\":100,\"coverageLimit\":800}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"));
    }

    @Test
    void missingSettlementReturnsNotFound() throws Exception {
        when(service.findByClaimId(88L)).thenReturn(Optional.empty());
        mvc.perform(get("/settlements/88")).andExpect(status().isNotFound());
    }

    private Settlement settlement(Long claimId) {
        Settlement settlement = new Settlement();
        settlement.setClaimId(claimId);
        settlement.setClaimAmount(900);
        settlement.setDeductible(100);
        settlement.setCoverageLimit(800);
        return settlement;
    }
}
