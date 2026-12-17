package com.vacances.bookingservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Envoi de notifications : une panne du service de notification ne doit jamais
 * empêcher une réservation, l'erreur est donc seulement journalisée.
 */
@Slf4j
@Component
public class NotificationClient {

    private final RestClient restClient;

    public NotificationClient(@Qualifier("notificationRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public void envoyer(Long destinataireId, String type, String message) {
        try {
            restClient.post()
                    .uri("/api/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("destinataireId", destinataireId, "type", type, "message", message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.warn("Notification {} non envoyée : {}", type, e.getMessage());
        }
    }
}
