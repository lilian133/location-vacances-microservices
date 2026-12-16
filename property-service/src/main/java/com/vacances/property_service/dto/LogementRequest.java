package com.vacances.property_service.dto;

import com.vacances.property_service.model.TypeLogement;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Set;

public record LogementRequest(
        @NotBlank String nom,
        @NotBlank String adresse,
        @NotBlank String ville,
        @Min(1) int capacite,
        @Min(0) int nombreChambres,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal prixParNuit,
        String description,
        @NotNull TypeLogement type,
        @NotNull Long agenceId,
        @NotNull Long proprietaireId,
        Set<Long> equipementIds) {
}
