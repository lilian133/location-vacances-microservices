package com.vacances.reviewservice.client;

import com.vacances.reviewservice.exception.ResourceNotFoundException;
import com.vacances.reviewservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BookingClient {

    private final RestClient restClient;

    public BookingClient(@Qualifier("bookingRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public SejourDto trouverSejour(Long id) {
        try {
            return restClient.get().uri("/api/sejours/{id}", id).retrieve().body(SejourDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Séjour introuvable : " + id);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Le service de réservation est indisponible");
        }
    }
}
