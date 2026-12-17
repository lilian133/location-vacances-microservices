package com.vacances.listingservice.client;

import com.vacances.listingservice.exception.ResourceNotFoundException;
import com.vacances.listingservice.exception.ServiceUnavailableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Appelle property-service par son nom logique : Eureka et le load balancer
 * résolvent l'adresse réelle.
 */
@Component
public class PropertyClient {

    private final RestClient restClient;

    public PropertyClient(RestClient propertyRestClient) {
        this.restClient = propertyRestClient;
    }

    public LogementDto trouverLogement(Long id) {
        try {
            return restClient.get()
                    .uri("/api/logements/{id}", id)
                    .retrieve()
                    .body(LogementDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Logement introuvable : " + id);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Le service des logements est indisponible");
        }
    }
}
