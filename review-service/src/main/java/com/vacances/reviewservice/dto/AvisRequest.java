package com.vacances.reviewservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AvisRequest(
        @NotNull Long sejourId,
        @Min(value = 1, message = "La note minimale est 1") @Max(value = 5, message = "La note maximale est 5") int note,
        @Size(max = 2000) String commentaire) {
}
