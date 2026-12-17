package com.vacances.listingservice.dto;

import com.vacances.listingservice.model.TarifSaisonnier;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TarifResponse(Long id, LocalDate dateDebut, LocalDate dateFin, BigDecimal prixParNuit) {

    public static TarifResponse from(TarifSaisonnier t) {
        return new TarifResponse(t.getId(), t.getDateDebut(), t.getDateFin(), t.getPrixParNuit());
    }
}
