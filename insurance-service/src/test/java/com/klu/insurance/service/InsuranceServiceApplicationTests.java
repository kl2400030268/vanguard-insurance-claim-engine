package com.klu.insurance.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.klu.insurance.model.Insurance;
import com.klu.insurance.repository.InsuranceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:insurance-tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=review-two-test-secret-with-more-than-32-bytes",
        "eureka.client.enabled=false"
})
class InsuranceServiceApplicationTests {
    @Autowired
    private InsuranceRepository repository;

    @Test
    void contextLoads() {
        assertThat(repository).isNotNull();
    }

    @Test
    @Transactional
    void persistsAndRetrievesPolicyById() {
        Insurance policy = new Insurance();
        policy.setId(90210L);
        policy.setPolicyNumber("TEST-90210");
        policy.setCustomerName("Test Customer");
        policy.setInsuranceType("HEALTH");
        policy.setPremium(100.0);
        policy.setStatus("ACTIVE");
        policy.setCoverageLimit(1000.0);
        policy.setDeductible(50.0);

        repository.save(policy);

        assertThat(repository.findById(90210L)).get()
                .extracting(Insurance::getPolicyNumber).isEqualTo("TEST-90210");
    }
}
