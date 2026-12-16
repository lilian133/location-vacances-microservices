package com.vacances.property_service.dto;

import com.vacances.property_service.model.Logement;
import com.vacances.property_service.model.TypeLogement;

import java.math.BigDecimal;
import java.util.List;

public record LogementResponse(
        Long id,
        String nom,
        String adresse,
        String ville,
        int capacite,
        int nombreChambres,
        BigDecimal prixParNuit,
        String description,
        boolean actif,
        TypeLogement type,
        Long agenceId,
        Long proprietaireId,
        List<EquipementResponse> equipements,
        List<PhotoResponse> photos) {

    public static LogementResponse from(Logement l) {
        return new LogementResponse(
                l.getId(), l.getNom(), l.getAdresse(), l.getVille(), l.getCapacite(),
                l.getNombreChambres(), l.getPrixParNuit(), l.getDescription(), l.isActif(),
                l.getType(), l.getAgence().getId(), l.getProprietaire().getId(),
                l.getEquipements().stream().map(EquipementResponse::from).toList(),
                l.getPhotos().stream().map(PhotoResponse::from).toList());
    }
}
