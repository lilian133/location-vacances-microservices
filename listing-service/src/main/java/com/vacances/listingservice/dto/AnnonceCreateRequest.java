package com.vacances.listingservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AnnonceCreateRequest(
        @NotNull Long logementId,
        @NotBlank String titre,
        String description) {
}
