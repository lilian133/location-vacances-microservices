package com.vacances.bookingservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservations")
@Getter
@Setter
@NoArgsConstructor
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Références vers les autres services (liens par identifiant)
    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private Long annonceId;

    @Column(nullable = false)
    private Long logementId;

    @Column(nullable = false)
    private LocalDate dateArrivee;

    @Column(nullable = false)
    private LocalDate dateDepart;

    @Column(nullable = false)
    private int nbVoyageurs;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    private LocalDateTime dateExpiration;

    private LocalDateTime dateAnnulation;

    @Column(precision = 10, scale = 2)
    private BigDecimal montantRembourse;
}
