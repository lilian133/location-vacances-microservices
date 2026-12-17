package com.vacances.listingservice.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ReserverRequest(
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @NotNull Long reservationId) {
}
