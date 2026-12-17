package com.vacances.listingservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Une période est l'intervalle [dateDebut, dateFin[ : la date de fin correspond au jour du départ.
 */
@Entity
@Table(name = "periodes_disponibilite")
@Getter
@Setter
@NoArgsConstructor
public class PeriodeDisponibilite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "annonce_id")
    private Annonce annonce;

    @Column(nullable = false)
    private LocalDate dateDebut;

    @Column(nullable = false)
    private LocalDate dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPeriode statut;

    // Renseigné pour les périodes RESERVEE : identifiant de la réservation (booking-service)
    private Long reservationId;
}
