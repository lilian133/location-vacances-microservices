package com.vacances.bookingservice.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDate;
import java.util.Map;

@Component
public class ListingClient {

    private final RestClient restClient;

    public ListingClient(@Qualifier("listingRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public AnnonceDto trouverAnnonce(Long id) {
        try {
            return restClient.get().uri("/api/annonces/{id}", id).retrieve().body(AnnonceDto.class);
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "annonce");
        }
    }

    public DisponibiliteDto disponibilite(Long id, LocalDate arrivee, LocalDate depart, int voyageurs) {
        try {
            return restClient.get()
                    .uri("/api/annonces/{id}/disponibilite?arrivee={a}&depart={d}&voyageurs={v}",
                            id, arrivee.toString(), depart.toString(), voyageurs)
                    .retrieve()
                    .body(DisponibiliteDto.class);
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "annonce");
        }
    }

    public void reserver(Long annonceId, LocalDate debut, LocalDate fin, Long reservationId) {
        try {
            restClient.post()
                    .uri("/api/annonces/{id}/reserver", annonceId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("dateDebut", debut.toString(), "dateFin", fin.toString(),
                            "reservationId", reservationId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "annonces (dates déjà prises)");
        }
    }

    public void liberer(Long annonceId, Long reservationId) {
        try {
            restClient.delete()
                    .uri("/api/annonces/{id}/reservations/{rid}", annonceId, reservationId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "annonces");
        }
    }
}
