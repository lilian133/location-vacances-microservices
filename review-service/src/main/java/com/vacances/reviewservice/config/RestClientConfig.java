package com.vacances.reviewservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    // Builder "normal", prioritaire : c'est lui que le client Eureka utilise.
    // Sans lui, Eureka passerait par le load balancer pour joindre Eureka lui-même (boucle) et ne s'enregistrerait pas.
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    // Builder réservé à nos appels entre services (noms logiques résolus via Eureka)
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    // "booking-service" est un nom logique résolu via Eureka
    @Bean
    public RestClient bookingRestClient(@LoadBalanced RestClient.Builder builder) {
        return builder.clone().baseUrl("http://booking-service").build();
    }
}
