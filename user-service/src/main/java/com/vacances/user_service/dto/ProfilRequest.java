package com.vacances.user_service.dto;

import jakarta.validation.constraints.NotBlank;

/** Informations qu'un utilisateur peut modifier lui-même (l'e-mail et le rôle ne changent pas). */
public record ProfilRequest(
        @NotBlank String nom,
        @NotBlank String prenom,
        String telephone) {
}
