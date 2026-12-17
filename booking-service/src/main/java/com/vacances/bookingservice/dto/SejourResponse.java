package com.vacances.bookingservice.dto;

import com.vacances.bookingservice.model.Sejour;
import com.vacances.bookingservice.model.StatutSejour;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SejourResponse(
        Long id,
        Long reservationId,
        Long clientId,
        Long logementId,
        LocalDate dateArrivee,
        LocalDate dateDepart,
        StatutSejour statut,
        LocalDateTime dateCheckIn,
        LocalDateTime dateCheckOut) {

    public static SejourResponse from(Sejour s) {
        return new SejourResponse(s.getId(), s.getReservation().getId(), s.getClientId(), s.getLogementId(),
                s.getDateArrivee(), s.getDateDepart(), s.getStatut(), s.getDateCheckIn(), s.getDateCheckOut());
    }
}
