package com.vacances.listingservice.dto;

import com.vacances.listingservice.model.Annonce;
import com.vacances.listingservice.model.StatutAnnonce;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnnonceResponse(
        Long id,
        Long logementId,
        String titre,
        String description,
        String ville,
        int capacite,
        BigDecimal prixParNuit,
        List<String> equipements,
        StatutAnnonce statut,
        LocalDate datePublication) {

    public static AnnonceResponse from(Annonce a) {
        return new AnnonceResponse(a.getId(), a.getLogementId(), a.getTitre(), a.getDescription(),
                a.getVille(), a.getCapacite(), a.getPrixParNuit(),
                a.getEquipements().stream().sorted().toList(),
                a.getStatut(), a.getDatePublication());
    }
}
