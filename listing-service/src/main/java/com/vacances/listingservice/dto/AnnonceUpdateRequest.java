package com.vacances.listingservice.dto;

import jakarta.validation.constraints.NotBlank;

public record AnnonceUpdateRequest(
        @NotBlank String titre,
        String description) {
}
