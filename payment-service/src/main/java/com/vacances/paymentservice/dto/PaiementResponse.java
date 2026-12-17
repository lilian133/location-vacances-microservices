package com.vacances.paymentservice.dto;

import com.vacances.paymentservice.model.MethodePaiement;
import com.vacances.paymentservice.model.Paiement;
import com.vacances.paymentservice.model.StatutPaiement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaiementResponse(
        Long id,
        Long reservationId,
        Long clientId,
        BigDecimal montant,
        MethodePaiement methode,
        StatutPaiement statut,
        String reference,
        String motifEchec,
        LocalDateTime datePaiement) {

    public static PaiementResponse from(Paiement p) {
        return new PaiementResponse(p.getId(), p.getReservationId(), p.getClientId(), p.getMontant(),
                p.getMethode(), p.getStatut(), p.getReference(), p.getMotifEchec(), p.getDatePaiement());
    }
}
