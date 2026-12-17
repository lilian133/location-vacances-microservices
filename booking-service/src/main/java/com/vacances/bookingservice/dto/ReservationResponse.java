package com.vacances.bookingservice.dto;

import com.vacances.bookingservice.model.Reservation;
import com.vacances.bookingservice.model.StatutReservation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long clientId,
        Long annonceId,
        Long logementId,
        LocalDate dateArrivee,
        LocalDate dateDepart,
        int nbVoyageurs,
        BigDecimal prixTotal,
        StatutReservation statut,
        LocalDateTime dateCreation,
        LocalDateTime dateExpiration,
        LocalDateTime dateAnnulation,
        BigDecimal montantRembourse) {

    public static ReservationResponse from(Reservation r) {
        return new ReservationResponse(r.getId(), r.getClientId(), r.getAnnonceId(), r.getLogementId(),
                r.getDateArrivee(), r.getDateDepart(), r.getNbVoyageurs(), r.getPrixTotal(), r.getStatut(),
                r.getDateCreation(), r.getDateExpiration(), r.getDateAnnulation(), r.getMontantRembourse());
    }
}
