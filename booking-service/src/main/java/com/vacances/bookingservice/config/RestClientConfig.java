package com.vacances.bookingservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

@Configuration
@EnableScheduling
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    // Les noms de services (listing-service, ...) sont résolus via Eureka

    @Bean
    public RestClient listingRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.clone().baseUrl("http://listing-service").build();
    }

    @Bean
    public RestClient paymentRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.clone().baseUrl("http://payment-service").build();
    }

    @Bean
    public RestClient propertyRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.clone().baseUrl("http://property-service").build();
    }

    @Bean
    public RestClient notificationRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.clone().baseUrl("http://notification-service").build();
    }
}
