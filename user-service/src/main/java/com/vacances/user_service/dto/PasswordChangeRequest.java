package com.vacances.user_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank String ancienMotDePasse,
        @NotBlank @Size(min = 8) String nouveauMotDePasse) {
}
