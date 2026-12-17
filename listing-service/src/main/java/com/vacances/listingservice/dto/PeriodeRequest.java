package com.vacances.listingservice.dto;

import com.vacances.listingservice.model.StatutPeriode;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PeriodeRequest(
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @NotNull StatutPeriode statut) {
}
