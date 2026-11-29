package com.klu.insurance.claim;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.time.Duration;

@Configuration
public class ClientConfig {
    private static SimpleClientHttpRequestFactory timedRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }

    @Bean
    @org.springframework.context.annotation.Primary
    RestClient.Builder restClientBuilder() { return RestClient.builder().requestFactory(timedRequestFactory()); }

    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() { return RestClient.builder().requestFactory(timedRequestFactory()); }
}
