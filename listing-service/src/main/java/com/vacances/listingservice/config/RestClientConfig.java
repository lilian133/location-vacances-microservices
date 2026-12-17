package com.vacances.listingservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    // "property-service" est un nom logique résolu via Eureka
    @Bean
    public RestClient propertyRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.baseUrl("http://property-service").build();
    }
}
