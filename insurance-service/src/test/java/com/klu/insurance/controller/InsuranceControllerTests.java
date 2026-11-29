package com.klu.insurance.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.klu.insurance.model.Insurance;
import com.klu.insurance.service.ApiExceptionHandler;
import com.klu.insurance.service.InsuranceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class InsuranceControllerTests {
    @Mock InsuranceService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new InsuranceController(service))
                .setControllerAdvice(new ApiExceptionHandler()).setValidator(validator).build();
    }

    @Test
    void createsValidPolicyAndReturnsCreated() throws Exception {
        when(service.saveInsurance(org.mockito.ArgumentMatchers.any(Insurance.class)))
                .thenAnswer(call -> call.getArgument(0));

        mvc.perform(post("/insurance").contentType("application/json").content(validPolicy()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1001))
                .andExpect(jsonPath("$.policyNumber").value("VM-1001"));

        verify(service).saveInsurance(org.mockito.ArgumentMatchers.any(Insurance.class));
    }

    @Test
    void rejectsPolicyWithMissingRequiredFields() throws Exception {
        mvc.perform(post("/insurance").contentType("application/json")
                        .content("{\"id\":1001,\"premium\":0,\"coverageLimit\":1000,\"deductible\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"));
        verify(service, never()).saveInsurance(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void missingPolicyReturnsNotFound() throws Exception {
        when(service.getInsuranceById(404L)).thenReturn(null);
        mvc.perform(get("/insurance/404")).andExpect(status().isNotFound());
    }

    private static String validPolicy() {
        return "{\"id\":1001,\"policyNumber\":\"VM-1001\",\"customerName\":\"Demo Customer\","
                + "\"insuranceType\":\"HEALTH\",\"premium\":120,\"status\":\"ACTIVE\","
                + "\"coverageLimit\":5000,\"deductible\":100}";
    }
}
