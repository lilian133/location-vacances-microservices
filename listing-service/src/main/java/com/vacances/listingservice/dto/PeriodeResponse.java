package com.vacances.listingservice.dto;

import com.vacances.listingservice.model.PeriodeDisponibilite;
import com.vacances.listingservice.model.StatutPeriode;

import java.time.LocalDate;

public record PeriodeResponse(
        Long id,
        LocalDate dateDebut,
        LocalDate dateFin,
        StatutPeriode statut,
        Long reservationId) {

    public static PeriodeResponse from(PeriodeDisponibilite p) {
        return new PeriodeResponse(p.getId(), p.getDateDebut(), p.getDateFin(), p.getStatut(), p.getReservationId());
    }
}
