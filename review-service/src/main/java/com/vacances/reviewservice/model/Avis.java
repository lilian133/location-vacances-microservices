package com.vacances.reviewservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "avis")
@Getter
@Setter
@NoArgsConstructor
public class Avis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Références vers booking-service et property-service (liens par identifiant)
    @Column(nullable = false, unique = true)
    private Long sejourId;

    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false)
    private Long logementId;

    @Column(nullable = false)
    private int note;

    @Column(length = 2000)
    private String commentaire;

    @Column(nullable = false)
    private LocalDate dateAvis;
}
