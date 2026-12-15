package com.vacances.user_service.dto;

import com.vacances.user_service.model.Role;
import com.vacances.user_service.model.Utilisateur;

public record UtilisateurResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        boolean actif,
        Role role,
        Long agenceId) {

    public static UtilisateurResponse from(Utilisateur u) {
        return new UtilisateurResponse(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), u.isActif(), u.getRole(), u.getAgenceId());
    }
}