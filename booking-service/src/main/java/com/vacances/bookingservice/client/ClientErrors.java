package com.vacances.bookingservice.client;

import com.vacances.bookingservice.exception.BadRequestException;
import com.vacances.bookingservice.exception.ConflictException;
import com.vacances.bookingservice.exception.ResourceNotFoundException;
import com.vacances.bookingservice.exception.ServiceUnavailableException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

final class ClientErrors {

    private ClientErrors() {
    }

    // Traduit une erreur d'appel REST en exception métier de ce service
    static RuntimeException traduire(RestClientException e, String ressource) {
        if (e instanceof HttpClientErrorException.NotFound) {
            return new ResourceNotFoundException(ressource + " introuvable");
        }
        if (e instanceof HttpClientErrorException.Conflict) {
            return new ConflictException("Conflit : " + ressource + " n'accepte pas cette opération");
        }
        if (e instanceof HttpClientErrorException) {
            return new BadRequestException("Requête refusée par le service " + ressource);
        }
        return new ServiceUnavailableException("Le service " + ressource + " est indisponible");
    }
}
