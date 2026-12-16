package com.vacances.property_service.dto;

import com.vacances.property_service.model.Proprietaire;

public record ProprietaireResponse(Long id, String nom, String prenom, String email,
                                   String telephone, String adresse, Long utilisateurId) {

    public static ProprietaireResponse from(Proprietaire p) {
        return new ProprietaireResponse(p.getId(), p.getNom(), p.getPrenom(), p.getEmail(),
                p.getTelephone(), p.getAdresse(), p.getUtilisateurId());
    }
}
