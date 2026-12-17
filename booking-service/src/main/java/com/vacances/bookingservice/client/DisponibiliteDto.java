package com.vacances.bookingservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record DisponibiliteDto(Long annonceId, boolean disponible, String raison,
                               int nbNuits, BigDecimal prixTotal, int capacite) {
}
