package com.vacances.listingservice.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "annonces")
@Getter
@Setter
@NoArgsConstructor
public class Annonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Référence vers le logement dans property-service (lien par identifiant)
    @Column(nullable = false, unique = true)
    private Long logementId;

    @Column(nullable = false)
    private String titre;

    @Column(length = 2000)
    private String description;

    // Données copiées depuis property-service pour la recherche (duplication volontaire)
    @Column(nullable = false)
    private String ville;

    @Column(nullable = false)
    private int capacite;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prixParNuit;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "annonce_equipements", joinColumns = @JoinColumn(name = "annonce_id"))
    @Column(name = "equipement")
    private Set<String> equipements = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutAnnonce statut = StatutAnnonce.BROUILLON;

    private LocalDate datePublication;
}
