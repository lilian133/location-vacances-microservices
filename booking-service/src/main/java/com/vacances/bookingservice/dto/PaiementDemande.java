package com.vacances.bookingservice.dto;

import com.vacances.bookingservice.model.MethodePaiement;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PaiementDemande(
        @NotNull MethodePaiement methode,
        @Pattern(regexp = "^[0-9]{13,19}$", message = "Numéro de carte invalide") String numeroCarte) {
}
