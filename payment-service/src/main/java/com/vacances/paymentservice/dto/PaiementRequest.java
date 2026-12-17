package com.vacances.paymentservice.dto;

import com.vacances.paymentservice.model.MethodePaiement;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record PaiementRequest(
        @NotNull Long reservationId,
        @NotNull Long clientId,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal montant,
        @NotNull MethodePaiement methode,
        @Pattern(regexp = "^[0-9]{13,19}$", message = "Numéro de carte invalide") String numeroCarte) {
}
