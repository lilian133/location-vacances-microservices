package com.vacances.property_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AgenceRequest(
        @NotBlank String nom,
        @NotBlank String ville,
        String telephone,
        @Email String email) {
}
