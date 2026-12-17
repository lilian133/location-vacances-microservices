package com.vacances.bookingservice.client;

import com.vacances.bookingservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class PropertyClient {

    private final RestClient restClient;

    public PropertyClient(@Qualifier("propertyRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    // Identifiants des logements appartenant au propriétaire lié à ce compte utilisateur
    public List<Long> idsLogementsDuProprietaire(Long utilisateurId) {
        try {
            IdDto proprietaire = restClient.get()
                    .uri("/api/proprietaires/par-utilisateur/{id}", utilisateurId)
                    .retrieve()
                    .body(IdDto.class);
            if (proprietaire == null) {
                return List.of();
            }
            List<IdDto> logements = restClient.get()
                    .uri("/api/logements?proprietaireId={id}", proprietaire.id())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<IdDto>>() {
                    });
            return logements == null ? List.of() : logements.stream().map(IdDto::id).toList();
        } catch (HttpClientErrorException.NotFound e) {
            return List.of();
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Le service des logements est indisponible");
        }
    }
}
