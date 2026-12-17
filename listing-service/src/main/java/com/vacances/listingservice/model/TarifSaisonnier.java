package com.vacances.listingservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Prix par nuit applicable sur l'intervalle [dateDebut, dateFin[.
 */
@Entity
@Table(name = "tarifs_saisonniers")
@Getter
@Setter
@NoArgsConstructor
public class TarifSaisonnier {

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

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixParNuit;
}
