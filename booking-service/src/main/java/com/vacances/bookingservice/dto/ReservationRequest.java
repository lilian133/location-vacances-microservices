package com.vacances.bookingservice.dto;

import com.vacances.bookingservice.model.MethodePaiement;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record ReservationRequest(
        @NotNull Long annonceId,
        @NotNull LocalDate dateArrivee,
        @NotNull LocalDate dateDepart,
        @Min(1) int nbVoyageurs,
        @NotNull MethodePaiement methode,
        @Pattern(regexp = "^[0-9]{13,19}$", message = "Numéro de carte invalide") String numeroCarte,
        Long clientId) {
}
