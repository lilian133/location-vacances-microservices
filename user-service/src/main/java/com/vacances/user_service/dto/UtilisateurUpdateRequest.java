package com.vacances.user_service.dto;

import com.vacances.user_service.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UtilisateurUpdateRequest(
        @NotBlank String nom,
        @NotBlank String prenom,
        String telephone,
        @NotNull Role role,
        Long agenceId) {
}