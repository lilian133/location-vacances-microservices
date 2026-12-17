package com.vacances.bookingservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "sejours")
@Getter
@Setter
@NoArgsConstructor
public class Sejour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", unique = true)
    private Reservation reservation;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private Long logementId;

    @Column(nullable = false)
    private LocalDate dateArrivee;

    @Column(nullable = false)
    private LocalDate dateDepart;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutSejour statut;

    private LocalDateTime dateCheckIn;

    private LocalDateTime dateCheckOut;
}
