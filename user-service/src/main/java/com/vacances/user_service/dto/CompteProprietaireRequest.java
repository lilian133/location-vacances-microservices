package com.vacances.user_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Création d'un compte propriétaire par un agent : le rôle est imposé par le service, jamais choisi par l'appelant. */
public record CompteProprietaireRequest(
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String motDePasse,
        String telephone) {
}
