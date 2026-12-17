package com.vacances.listingservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LogementDto(
        Long id,
        String nom,
        String ville,
        int capacite,
        BigDecimal prixParNuit,
        boolean actif,
        List<EquipementDto> equipements) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EquipementDto(Long id, String nom) {
    }
}
