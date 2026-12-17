package com.vacances.bookingservice.client;

import com.vacances.bookingservice.model.MethodePaiement;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
public class PaymentClient {

    private final RestClient restClient;

    public PaymentClient(@Qualifier("paymentRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    // Le numéro de carte est transmis tel quel au service de paiement : il n'est ni stocké ni journalisé ici
    public PaiementDto payer(Long reservationId, Long clientId, BigDecimal montant,
                             MethodePaiement methode, String numeroCarte) {
        Map<String, Object> corps = new HashMap<>();
        corps.put("reservationId", reservationId);
        corps.put("clientId", clientId);
        corps.put("montant", montant);
        corps.put("methode", methode.name());
        if (numeroCarte != null && !numeroCarte.isBlank()) {
            corps.put("numeroCarte", numeroCarte);
        }
        try {
            return restClient.post()
                    .uri("/api/paiements")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corps)
                    .retrieve()
                    .body(PaiementDto.class);
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "paiements");
        }
    }

    public PaiementDto rembourser(Long reservationId) {
        try {
            return restClient.post()
                    .uri("/api/paiements/reservation/{id}/rembourser", reservationId)
                    .retrieve()
                    .body(PaiementDto.class);
        } catch (RestClientException e) {
            throw ClientErrors.traduire(e, "paiements");
        }
    }
}
