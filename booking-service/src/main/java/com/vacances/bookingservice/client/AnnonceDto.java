package com.vacances.bookingservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AnnonceDto(Long id, Long logementId, String statut) {
}
