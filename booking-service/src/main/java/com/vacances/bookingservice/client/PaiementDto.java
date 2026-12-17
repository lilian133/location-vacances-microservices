package com.vacances.bookingservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaiementDto(Long id, Long reservationId, BigDecimal montant, String statut,
                          String reference, String motifEchec) {
}
